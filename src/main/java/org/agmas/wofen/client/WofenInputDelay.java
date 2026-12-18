package org.agmas.wofen.client;

import com.habitrain.core.api.client.session.ClientSessionLifecycle;
import java.util.ArrayDeque;
import java.util.Deque;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.player.Input;
import org.agmas.wofen.network.WofenDelayPayload;

/**
 * 震撼弹迟滞：移动与视角整体落后 1 秒生效。
 *
 * 只拦两条流的唯一写入口——KeyboardInput.tick 的字段写入、以及
 * MouseHandler 里对 turnPlayer 的那一次调用。位移与朝向各自只有这一处，覆盖即完整。
 *
 * 活动期由服务端包给定；到期后队列立即清空、恢复原样，不留残影。
 */
public final class WofenInputDelay implements ClientPlayNetworking.PlayPayloadHandler<WofenDelayPayload> {

    /** 输入落后量（毫秒）。 */
    public static final int DELAY_MS = 1000;

    /** 移动队列长度，等于落后量的 tick 数。 */
    private static final int MOVE_QUEUE_TICKS = DELAY_MS / 50;

    /** 鼠标队列上限，防异常暴涨。 */
    private static final int MOUSE_QUEUE_CAP = 400;

    private static long activeUntilMs = 0L;
    private static boolean wasActive = false;

    private static final Deque<Snap> MOVE_QUEUE = new ArrayDeque<>();
    private static final Deque<long[]> MOUSE_QUEUE = new ArrayDeque<>();

    private WofenInputDelay() {
    }

    public static void init() {
        ClientSessionLifecycle.registerParticipant("wofen", context -> {
            activeUntilMs = 0L;
            wasActive = false;
            replaying = false;
            MOVE_QUEUE.clear();
            MOUSE_QUEUE.clear();
            ACTION_QUEUE.clear();
        });
        ClientPlayNetworking.registerGlobalReceiver(WofenDelayPayload.TYPE, new WofenInputDelay());
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK
                .register(client -> tickActions());
    }

    @Override
    public void receive(WofenDelayPayload payload, ClientPlayNetworking.Context context) {
        context.client().execute(() -> {
            long until = System.currentTimeMillis() + payload.ms();
            if (until > activeUntilMs) activeUntilMs = until;
        });
    }

    private static boolean active() {
        return System.currentTimeMillis() < activeUntilMs;
    }

    /** 待执行的动作（攻击、使用、技能等一次性输入），到期后统一放行。 */
    private static final Deque<Object[]> ACTION_QUEUE = new ArrayDeque<>();

    /** 动作队列上限，防卡顿时堆积。 */
    private static final int ACTION_QUEUE_CAP = 64;

    /** 重放期间置真：放出去的动作会被各注入点再次看到，此时直接放行不排队。 */
    private static boolean replaying = false;

    /**
     * 事件型输入延迟入口。活动期返回 true 表示调用方应当立即返回、不执行原操作，
     * 该操作会在 DELAY_MS 之后由 tickActions 放出。
     */
    public static boolean deferAction(Runnable action) {
        if (replaying) return false;
        dropIfExpired();
        if (!active()) return false;
        ACTION_QUEUE.addLast(new Object[]{System.currentTimeMillis(), action});
        while (ACTION_QUEUE.size() > ACTION_QUEUE_CAP) ACTION_QUEUE.pollFirst();
        return true;
    }

    /** 每客户端 tick 调一次，把到期的动作放出去。 */
    public static void tickActions() {
        if (ACTION_QUEUE.isEmpty()) return;
        long now = System.currentTimeMillis();
        while (!ACTION_QUEUE.isEmpty() && ((Long) ACTION_QUEUE.peekFirst()[0]) <= now - DELAY_MS) {
            Runnable r = (Runnable) ACTION_QUEUE.pollFirst()[1];
            replaying = true;
            try {
                r.run();
            } catch (Throwable t) {
                org.agmas.wofen.Wofen.LOGGER.warn("[wofen] deferred action failed", t);
            } finally {
                replaying = false;
            }
        }
    }

    private static void dropIfExpired() {
        if (active()) {
            wasActive = true;
            return;
        }
        if (wasActive) {
            wasActive = false;
            MOVE_QUEUE.clear();
            MOUSE_QUEUE.clear();
            // 动作队列不能跟着清：状态帧丢了下一帧就补回来，动作丢了玩家白按一次。
            // 队列里剩余的动作仍由 tickActions 按到期时间逐个放出。
        }
    }

    /** KeyboardInput.tick 末尾调用：本帧输入压队，写回 1 秒前那帧。 */
    public static void pushAndApply(Input input) {
        dropIfExpired();
        if (!active()) return;

        MOVE_QUEUE.addLast(new Snap(input));
        if (MOVE_QUEUE.size() > MOVE_QUEUE_TICKS) {
            MOVE_QUEUE.pollFirst().apply(input);
        } else {
            Snap.clear(input);
        }
    }

    /**
     * 视角延迟：入队本帧的 accumulatedDX / DY，吐出 DELAY_MS 之前那一批的累加值。
     * 返回 null 表示不活动，调用方不该覆盖原字段。
     */
    public static double[] transformMouseDelta(double dx, double dy) {
        dropIfExpired();
        if (!active()) return null;

        MOUSE_QUEUE.addLast(new long[]{System.currentTimeMillis(),
                Double.doubleToRawLongBits(dx), Double.doubleToRawLongBits(dy)});
        while (MOUSE_QUEUE.size() > MOUSE_QUEUE_CAP) MOUSE_QUEUE.pollFirst();

        long now = System.currentTimeMillis();
        double ox = 0.0;
        double oy = 0.0;
        while (!MOUSE_QUEUE.isEmpty() && MOUSE_QUEUE.peekFirst()[0] <= now - DELAY_MS) {
            long[] e = MOUSE_QUEUE.pollFirst();
            ox += Double.longBitsToDouble(e[1]);
            oy += Double.longBitsToDouble(e[2]);
        }
        return new double[]{ox, oy};
    }

    /** 一帧移动输入的快照。 */
    private static final class Snap {
        private final float forward;
        private final float strafe;
        private final boolean up;
        private final boolean down;
        private final boolean leftKey;
        private final boolean rightKey;
        private final boolean jumping;
        private final boolean shift;

        Snap(Input in) {
            this.forward = in.forwardImpulse;
            this.strafe = in.leftImpulse;
            this.up = in.up;
            this.down = in.down;
            this.leftKey = in.left;
            this.rightKey = in.right;
            this.jumping = in.jumping;
            this.shift = in.shiftKeyDown;
        }

        void apply(Input in) {
            in.forwardImpulse = forward;
            in.leftImpulse = strafe;
            in.up = up;
            in.down = down;
            in.left = leftKey;
            in.right = rightKey;
            in.jumping = jumping;
            in.shiftKeyDown = shift;
        }

        static void clear(Input in) {
            in.forwardImpulse = 0.0f;
            in.leftImpulse = 0.0f;
            in.up = false;
            in.down = false;
            in.left = false;
            in.right = false;
            in.jumping = false;
            in.shiftKeyDown = false;
        }
    }
}
