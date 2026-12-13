// Loads the Emscripten HarfBuzz module + glue, then the Kotlin/JS executable.
import { initHarfBuzz } from '../../harfbuzz-kmp/build/npm/harfbuzz_glue.js';
await initHarfBuzz();
await import('./build/compileSync/js/main/developmentExecutable/kotlin/harfbuzz-kmp-examples-shape.js');
