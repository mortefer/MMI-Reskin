#include "../src/scene.c"
#include "../src/window.h"
/* from one scene to another, picture by picture: fly <kzb> <from> <to> <type> <line> <prefix> <step ms> <count> */
int main(int c,char**v){ static const int r[]={K_CAR,K_PHONE,K_TEL,K_CONNECT,K_NAV,K_MEDIA,K_RADIO,K_SOUND}; Anim a; char e[256]; Car k; int i,q,w,h,from=0,to=0; const Which*W=scene_which(atoi(v[4]),atoi(v[5])); static unsigned char b[400*240*4]; static const Words T={0,0,0,0,""}; int sm=0; (void)c;
 for(i=0;i<8;i++){ if(r[i]==atoi(v[2]))from=i; if(r[i]==atoi(v[3]))to=i; }
 if(!window_open(400,240,5,0,&sm,e,sizeof e)){puts(e);return 1;} w=400;h=240; memset(&k,0,sizeof k); if(!kzb_load(v[1],W->scene,W->atlas,&k,e,sizeof e)||!scene_init(&k,e,sizeof e)){puts(e);return 1;}
 anim_init(&a,r,8,from); for(i=0;i<200;i++){anim_step(&a,1/60.f);} scene_draw(w,h,&a,&T); anim_to(&a,to);
 for(q=0;q<atoi(v[8]);q++){ char n[99]; FILE*f; anim_step(&a,atoi(v[7])/1000.f); scene_draw(w,h,&a,&T); glReadPixels(0,0,w,h,GL_RGBA,GL_UNSIGNED_BYTE,b); sprintf(n,"%s%02d.ppm",v[6],q); f=fopen(n,"wb"); fprintf(f,"P6\n%d %d\n255\n",w,h); for(i=h-1;i>=0;i--){int x;for(x=0;x<w;x++)fwrite(b+(i*w+x)*4,3,1,f);} fclose(f);} return 0; }
