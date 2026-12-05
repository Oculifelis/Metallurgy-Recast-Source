package it.hurts.metallurgy_reforged.world;

/** Seeded improved Perlin noise, roughly -1..1. Immutable, so worldgen threads can share it. */
public final class VeinNoise {
    private final int[] perm=new int[512];
    private final double ox,oy,oz;
    public VeinNoise(long seed) {
        java.util.SplittableRandom random=new java.util.SplittableRandom(seed);
        int[] base=new int[256];for(int i=0;i<256;i++) base[i]=i;
        for(int i=255;i>0;i--) {int j=random.nextInt(i+1);int t=base[i];base[i]=base[j];base[j]=t;}
        for(int i=0;i<512;i++) perm[i]=base[i&255];
        ox=random.nextDouble()*256;oy=random.nextDouble()*256;oz=random.nextDouble()*256;
    }
    public double sample(double x,double y,double z) {
        x+=ox;y+=oy;z+=oz;
        int fx=(int)Math.floor(x),fy=(int)Math.floor(y),fz=(int)Math.floor(z);
        int X=fx&255,Y=fy&255,Z=fz&255;
        x-=fx;y-=fy;z-=fz;
        double u=fade(x),v=fade(y),w=fade(z);
        int A=perm[X]+Y,AA=perm[A]+Z,AB=perm[A+1]+Z,B=perm[X+1]+Y,BA=perm[B]+Z,BB=perm[B+1]+Z;
        return lerp(w,lerp(v,lerp(u,grad(perm[AA],x,y,z),grad(perm[BA],x-1,y,z)),lerp(u,grad(perm[AB],x,y-1,z),grad(perm[BB],x-1,y-1,z))),
            lerp(v,lerp(u,grad(perm[AA+1],x,y,z-1),grad(perm[BA+1],x-1,y,z-1)),lerp(u,grad(perm[AB+1],x,y-1,z-1),grad(perm[BB+1],x-1,y-1,z-1))));
    }
    private static double fade(double t) {return t*t*t*(t*(t*6-15)+10);}
    private static double lerp(double t,double a,double b) {return a+t*(b-a);}
    private static double grad(int hash,double x,double y,double z) {
        int h=hash&15;double u=h<8?x:y,v=h<4?y:h==12||h==14?x:z;
        return ((h&1)==0?u:-u)+((h&2)==0?v:-v);
    }
}
