/*
 * glibc 2.38+ redirects strtol/strtoul/... to __isoc23_* when _GNU_SOURCE is
 * defined (which HarfBuzz does). Kotlin/Native links Linux klibs against an
 * older sysroot that lacks those symbols, so keep the classic declarations.
 *
 * This header is force-included for Linux native builds only. Including
 * <features.h> first freezes its feature macros; overriding the redirect macro
 * afterwards prevents <stdlib.h> from renaming the declarations.
 */
#if defined(__linux__) && defined(__GLIBC__)
#include <features.h>
#undef __GLIBC_USE_C2X_STRTOL
#define __GLIBC_USE_C2X_STRTOL 0
#endif
