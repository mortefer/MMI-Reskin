/* Linked in by tests/memory.sh: counts what our own code takes from the heap, without Mesa's share. */
#include <malloc.h>
#include <stdio.h>
#include <stdlib.h>
static long cur, peak;
void *__real_malloc(size_t); void *__real_calloc(size_t, size_t); void *__real_realloc(void *, size_t); void __real_free(void *);
static void up(void *p) { long n = __sync_add_and_fetch(&cur, (long)malloc_usable_size(p)); if (n > peak) peak = n; }     /* two threads */
void *__wrap_malloc(size_t n) { void *p = __real_malloc(n); up(p); return p; }
void *__wrap_calloc(size_t a, size_t b) { void *p = __real_calloc(a, b); up(p); return p; }
void *__wrap_realloc(void *o, size_t n) { void *p; __sync_sub_and_fetch(&cur, (long)malloc_usable_size(o)); p = __real_realloc(o, n); up(p); return p; }
void __wrap_free(void *p) { __sync_sub_and_fetch(&cur, (long)malloc_usable_size(p)); __real_free(p); }
__attribute__((destructor)) static void end(void) { fprintf(stderr, "own heap: peak %.1f MB, left %ld bytes\n", peak / 1048576., cur); }
