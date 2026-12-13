// Regression test for Emscripten ALLOW_MEMORY_GROWTH: allocating a buffer
// larger than the initial heap must not leave the glue with detached views.
import { initHarfBuzz } from '@enaium/harfbuzz-kmp';

await initHarfBuzz();
const big = new Int8Array(40 * 1024 * 1024);
const blob = globalThis.hb_kmp_blob_create(big);
if (!blob) throw new Error('blob creation failed');
if (globalThis.hb_kmp_blob_length(blob) !== big.length) {
    throw new Error('blob length mismatch after heap growth');
}
globalThis.hb_kmp_blob_destroy(blob);
console.log('wasm memory-growth test passed');
