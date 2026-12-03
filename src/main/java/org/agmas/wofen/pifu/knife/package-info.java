/**
 * Bedrock 武器模型运行时（从 TaCZ 1.1.4 反编译后移植到 Fabric 1.21.1）。
 *
 * <p>分层：</p>
 * <ul>
 *   <li>{@code client.model.bedrock} —— 模型解析与绘制（骨骼、方块、per-face UV）</li>
 *   <li>{@code api.client.animation} —— bedrock 动画运行时（关键帧、插值、控制器）</li>
 *   <li>{@code client.resource.pojo} —— 对应的 Gson POJO</li>
 *   <li>{@code client} —— 本工程的适配层：{@code McsKnifeAssets} / {@code McsKnifeModel} / {@code McsKnifeRenderer}</li>
 * </ul>
 *
 * <p>单位约定：模型空间用像素（1 像素 = 1/16 格），动画位移通道按"格"存储。
 * 详见交接包的 {@code AGENTS.md}。</p>
 */
package org.agmas.wofen.pifu.knife;
