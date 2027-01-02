/* No graphics at all: for tests/threads.sh, which only watches our own two threads. SLOW: a picture takes that many ms. */
#include "window.h"
#include <GLES2/gl2.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
int window_open(int w, int h, int id, int smooth, int *got, char *err, int n) { (void)w; (void)h; (void)id; (void)smooth; (void)err; (void)n; *got = 0; return !getenv("NOWINDOW"); }
void window_interval(int n) { (void)n; }
int window_swap(void) { usleep(getenv("SLOW") ? atoi(getenv("SLOW")) * 1000 : 4000); return 1; }
void window_close(void) { }
double window_idle(int *n) { *n = 0; return -1; }
long window_free_kb(void) { return 500000; }
static GLuint names;
static void N(GLsizei n, GLuint *o) { while (n-- > 0) *o++ = ++names; }
/* reads all it is given, as the driver would */
static void eat(const void *d, long n) { static volatile unsigned sum; const unsigned char *p = d; while (p && n-- > 0) sum += *p++; }
void glGenBuffers(GLsizei n, GLuint *o) { N(n, o); }
void glGenTextures(GLsizei n, GLuint *o) { N(n, o); }
void glBufferData(GLenum t, GLsizeiptr n, const void *d, GLenum u) { (void)t; (void)u; eat(d, n); }
void glCompressedTexImage2D(GLenum t, GLint l, GLenum f, GLsizei w, GLsizei h, GLint b, GLsizei n, const void *d) { (void)t; (void)l; (void)f; (void)w; (void)h; (void)b; eat(d, n); }
GLuint glCreateShader(GLenum t) { (void)t; return ++names; }
GLuint glCreateProgram(void) { return ++names; }
void glGetShaderiv(GLuint s, GLenum p, GLint *o) { (void)s; (void)p; *o = 1; }
void glGetProgramiv(GLuint s, GLenum p, GLint *o) { (void)s; (void)p; *o = 1; }
GLenum glGetError(void) { return 0; }
const GLubyte *glGetString(GLenum n) { (void)n; return (const GLubyte *)"none"; }
GLint glGetUniformLocation(GLuint p, const GLchar *n) { (void)p; (void)n; return 1; }
#define NOTHING(name, args) void name args { }
#pragma GCC diagnostic ignored "-Wunused-parameter"
NOTHING(glActiveTexture, (GLenum a)) NOTHING(glAttachShader, (GLuint a, GLuint b)) NOTHING(glBindAttribLocation, (GLuint a, GLuint b, const GLchar *c)) NOTHING(glBindBuffer, (GLenum a, GLuint b)) NOTHING(glBindTexture, (GLenum a, GLuint b)) NOTHING(glBlendFunc, (GLenum a, GLenum b))
NOTHING(glReadPixels, (GLint a, GLint b, GLsizei c, GLsizei d, GLenum e, GLenum f, void *g)) NOTHING(glBlendColor, (GLfloat a, GLfloat b, GLfloat c, GLfloat d)) NOTHING(glDepthRangef, (GLfloat a, GLfloat b)) NOTHING(glClear, (GLbitfield a)) NOTHING(glClearColor, (GLfloat a, GLfloat b, GLfloat c, GLfloat d)) NOTHING(glColorMask, (GLboolean a, GLboolean b, GLboolean c, GLboolean d)) NOTHING(glCompileShader, (GLuint a)) NOTHING(glDeleteBuffers, (GLsizei a, const GLuint *b)) NOTHING(glDeleteProgram, (GLuint a)) NOTHING(glDeleteShader, (GLuint a)) NOTHING(glDeleteTextures, (GLsizei a, const GLuint *b))
NOTHING(glDepthFunc, (GLenum a)) NOTHING(glDepthMask, (GLboolean a)) NOTHING(glDisable, (GLenum a)) NOTHING(glDrawArrays, (GLenum a, GLint b, GLsizei c)) NOTHING(glDrawElements, (GLenum a, GLsizei b, GLenum c, const void *d)) NOTHING(glEnable, (GLenum a)) NOTHING(glEnableVertexAttribArray, (GLuint a)) NOTHING(glFinish, (void)) NOTHING(glFrontFace, (GLenum a))
NOTHING(glGetProgramInfoLog, (GLuint a, GLsizei b, GLsizei *c, GLchar *d)) NOTHING(glGetShaderInfoLog, (GLuint a, GLsizei b, GLsizei *c, GLchar *d)) NOTHING(glLineWidth, (GLfloat a)) NOTHING(glLinkProgram, (GLuint a)) NOTHING(glPixelStorei, (GLenum a, GLint b)) NOTHING(glScissor, (GLint a, GLint b, GLsizei c, GLsizei d)) NOTHING(glShaderSource, (GLuint a, GLsizei b, const GLchar *const *c, const GLint *d))
NOTHING(glTexImage2D, (GLenum a, GLint b, GLint c, GLsizei d, GLsizei e, GLint f, GLenum g, GLenum h, const void *i)) NOTHING(glTexParameteri, (GLenum a, GLenum b, GLint c)) NOTHING(glUniform1i, (GLint a, GLint b)) NOTHING(glUniform3f, (GLint a, GLfloat b, GLfloat c, GLfloat d)) NOTHING(glUniform4f, (GLint a, GLfloat b, GLfloat c, GLfloat d, GLfloat e)) NOTHING(glUniform4fv, (GLint a, GLsizei b, const GLfloat *c)) NOTHING(glUniformMatrix4fv, (GLint a, GLsizei b, GLboolean c, const GLfloat *d)) NOTHING(glUseProgram, (GLuint a)) NOTHING(glVertexAttribPointer, (GLuint a, GLint b, GLenum c, GLboolean d, GLsizei e, const void *f)) NOTHING(glViewport, (GLint a, GLint b, GLsizei c, GLsizei d))
NOTHING(glCopyTexImage2D, (GLenum a, GLint b, GLenum c, GLint d, GLint e, GLsizei f, GLsizei g, GLint h))
NOTHING(glCopyTexSubImage2D, (GLenum a, GLint b, GLint c, GLint d, GLint e, GLint f, GLsizei g, GLsizei h))
void glGetIntegerv(GLenum a, GLint *v) { if (a != GL_VIEWPORT) { *v = 8; return; } (void)a; v[0] = v[1] = 0; v[2] = 800; v[3] = 480; }     /* only asked for the viewport */
NOTHING(glPolygonOffset, (GLfloat a, GLfloat b)) NOTHING(glUniform2f, (GLint a, GLfloat b, GLfloat c)) NOTHING(glUniform3fv, (GLint a, GLsizei b, const GLfloat *c)) NOTHING(glGenerateMipmap, (GLenum a))
