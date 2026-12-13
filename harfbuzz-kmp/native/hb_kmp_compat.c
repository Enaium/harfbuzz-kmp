/*
 * glibc 2.38+ compiles strtol() calls as __isoc23_strtol() when _GNU_SOURCE
 * is active (HarfBuzz enables it). Kotlin/Native's Linux sysroot predates
 * those symbols, and older glibc runtimes do not provide them either.
 *
 * Provide weak fallbacks in the same object that exposes the Kotlin/Native C
 * entry points, so static links resolve them. Hidden visibility keeps the JNI
 * shared libraries from exporting these compatibility symbols.
 */
#if defined(__linux__) && !defined(__ANDROID__)
extern long strtol(const char *, char **, int);
extern unsigned long strtoul(const char *, char **, int);
extern long long strtoll(const char *, char **, int);
extern unsigned long long strtoull(const char *, char **, int);

#define HB_KMP_COMPAT __attribute__((weak, visibility("hidden")))

HB_KMP_COMPAT long __isoc23_strtol(const char *n, char **e, int b)
{
    return strtol(n, e, b);
}

HB_KMP_COMPAT unsigned long __isoc23_strtoul(const char *n, char **e, int b)
{
    return strtoul(n, e, b);
}

HB_KMP_COMPAT long long __isoc23_strtoll(const char *n, char **e, int b)
{
    return strtoll(n, e, b);
}

HB_KMP_COMPAT unsigned long long __isoc23_strtoull(const char *n, char **e, int b)
{
    return strtoull(n, e, b);
}

#undef HB_KMP_COMPAT
#endif
