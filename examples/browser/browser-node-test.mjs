// Runs the Kotlin/Wasm browser example under Node after loading the HarfBuzz
// glue (which populates the globalThis hb_kmp_* functions).
import { initHarfBuzz } from '@enaium/harfbuzz-kmp';
await initHarfBuzz();
await import('./harfbuzz-kmp-examples-browser.mjs');
