/* The unit's dmdt ends with _exit, which throws away what it printed into a file. Loaded into it, this writes it out first. */
#include <stdio.h>
#include <stdlib.h>
void _exit(int s) { fflush(NULL); _Exit(s); }
