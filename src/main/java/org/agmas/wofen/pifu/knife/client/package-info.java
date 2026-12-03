/**
 * 适配层：把 Bedrock 模型接到 Minecraft 的物品渲染上。
 *
 * <ul>
 *   <li>{@code McsKnifeAssets} —— 清单/资源加载与缓存（geo、anim、display、贴图）</li>
 *   <li>{@code McsKnifeModel} —— 定位节点路径、手部渲染、三层动画合成（基础层/移动层/主轨）</li>
 *   <li>{@code McsKnifeRenderer} —— 两条第三人称链、第一人称链、动作裁剪</li>
 * </ul>
 *
 * <p>坐标：第三人称"有作者 transforms"走 LR 链，否则走 {@code thirdperson_hand} 节点链；
 * 第一人称以 {@code idle_view} 节点为锚点。详见交接包的 {@code AGENTS.md} 第 2 节。</p>
 */
package org.agmas.wofen.pifu.knife.client;
