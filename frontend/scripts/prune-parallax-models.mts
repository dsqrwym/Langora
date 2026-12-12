/**
 * 构建后清理 img-auto-parallax 永远不会用到的模型资源
 * 页面上的 <img-auto-parallax> 全部带 src-depth（构建期深度图），模型推理这条路只在元素没有 src-depth 时才会走
 * 但 Turbopack 仍会把它们当作静态资源产出
 *   depth-anything-v2-small-q4f16.*.onnx   19.1 MB
 *   fastdepth-320x256.*.onnx               5.4 MB
 *   ort-wasm-simd-threaded.asyncify.*.wasm 27.4 MB
 *   ort.webgpu.bundle.min.*.mjs            122 KB
 */
import {existsSync, readdirSync, rmSync, statSync} from "node:fs";
import {dirname, join, resolve} from "node:path";
import {fileURLToPath} from "node:url";

const MEDIA_DIR = join(resolve(dirname(fileURLToPath(import.meta.url)), ".."), ".next", "static", "media");
const isParallaxRuntimeAsset = (name: string): boolean =>
    name.endsWith(".onnx")
    || (name.startsWith("ort-") && name.endsWith(".wasm"))
    || (name.startsWith("ort.") && name.endsWith(".mjs"));

if (!existsSync(MEDIA_DIR)) {
    console.log("[prune] .next/static/media not found, skip (run next build first)");
} else {
    let removed = 0;
    let freed = 0;

    for (const name of readdirSync(MEDIA_DIR)) {
        if (!isParallaxRuntimeAsset(name)) continue;

        const file = join(MEDIA_DIR, name);
        freed += statSync(file).size;
        rmSync(file);
        removed += 1;
        console.log(`[prune] removed ${name}`);
    }

    console.log(
        removed === 0
            ? "[prune] nothing to remove"
            : `[prune] ${removed} files, ${(freed / 1048576).toFixed(1)} MB freed`,
    );
}
