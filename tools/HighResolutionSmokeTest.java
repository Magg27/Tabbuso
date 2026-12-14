import au.magg.tabbuso.TabCacheBounds;
import java.util.Random;

public final class HighResolutionSmokeTest {
    private static void require(boolean result, String label) {
        if (!result) throw new AssertionError(label);
    }
    private static TabCacheBounds full(int w, int h) {
        return TabCacheBounds.choose(w, h, w / 2, h / 2, 2, 10, 10, 100, 100, 1, false);
    }
    public static void main(String[] args) {
        for (int[] size : new int[][]{{1920,1080},{3840,2160},{4096,2160},{5120,2880},{5120,1440},{4096,4096}}) {
            var b = full(size[0],size[1]);
            require(b.fitsTextureLimit(16384), "full target " + b);
            System.out.printf("Full %dx%d: PASS, attachment_bytes=%d%n",size[0],size[1],b.attachmentBytes());
        }
        require(!full(4096,4097).fitsTextureLimit(16384), "area budget");
        require(!full(7680,4320).fitsTextureLimit(16384), "8K full budget");
        require(!full(5120,2880).fitsTextureLimit(4096), "device width");
        require(!full(2880,5120).fitsTextureLimit(4096), "device height");
        require(!full(0,1080).fitsTextureLimit(16384), "zero width");
        require(!full(1920,1080).fitsTextureLimit(0), "zero device limit");
        require(!full(Integer.MAX_VALUE,Integer.MAX_VALUE).fitsTextureLimit(Integer.MAX_VALUE), "overflow safe area");
        for (int[] size : new int[][]{{3840,2160},{5120,2880},{7680,4320},{10240,4320}}) {
            var b=TabCacheBounds.choose(size[0],size[1],size[0]/2,size[1]/2,2,100,100,700,500,1,true);
            require(b.cropped() && b.fitsTextureLimit(4096), "small crop on large window " + b);
            System.out.printf("Window %dx%d cropped %dx%d: PASS, attachment_bytes=%d%n",size[0],size[1],b.pixelWidth(),b.pixelHeight(),b.attachmentBytes());
        }
        var fallback=TabCacheBounds.choose(7680,4320,3840,2160,2,-1,10,700,500,1,true);
        require(!fallback.cropped() && !fallback.fitsTextureLimit(16384), "out of bounds fallback");
        Random rng=new Random(124);
        for (int i=0;i<10000;i++) {
            int w=rng.nextInt(20000)+1,h=rng.nextInt(20000)+1,max=rng.nextInt(20000)+1;
            var b=full(w,h);
            boolean expected=w<=max && h<=max && (long)w*h*8<=134217728L;
            require(b.fitsTextureLimit(max)==expected,"random limit " + b);
        }
        System.out.println("High-resolution smoke tests: PASS (10000 randomized cases plus fixed cases)");
    }
}
