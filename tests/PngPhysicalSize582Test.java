package com.halftonestudio;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;

/** 582: PNG artwork documents declare their physical size (pHYs) without altering the image. */
public final class PngPhysicalSize582Test {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static int int32(byte[] b,int at){return (b[at]&255)<<24|(b[at+1]&255)<<16|(b[at+2]&255)<<8|(b[at+3]&255);}
    public static void main(String[] args) throws Exception {
        BufferedImage img=new BufferedImage(37,23,BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<23;y++)for(int x=0;x<37;x++)img.setRGB(x,y,0xff000000|(x*7<<16)|(y*11<<8)|((x^y)*5&255));
        ByteArrayOutputStream plain=new ByteArrayOutputStream();ImageIO.write(img,"png",plain);
        byte[] src=plain.toByteArray();
        check(new String(src,12,4,StandardCharsets.US_ASCII).equals("IHDR"),"fixture starts with IHDR");
        check(!new String(src,StandardCharsets.ISO_8859_1).contains("pHYs"),"fixture has no pHYs");
        // Every write split the encoder could use: byte by byte, small chunks, one buffer.
        for(int split:new int[]{1,2,7,32,33,34,100,src.length}){
            ByteArrayOutputStream sink=new ByteArrayOutputStream();
            // 8 in board at 2,588 px over 219.2 mm, as exported on the SM-T510.
            double pxPerMm=2588/219.2;
            PngPhysicalSize png=new PngPhysicalSize(sink,pxPerMm,pxPerMm);
            for(int i=0;i<src.length;i+=split)png.write(src,i,Math.min(split,src.length-i));
            png.finish();
            byte[] out=sink.toByteArray();
            check(out.length==src.length+21,"exactly one 21-byte chunk added (split "+split+")");
            check(java.util.Arrays.equals(java.util.Arrays.copyOfRange(out,0,33),java.util.Arrays.copyOfRange(src,0,33)),"signature + IHDR unchanged");
            check(java.util.Arrays.equals(java.util.Arrays.copyOfRange(out,54,out.length),java.util.Arrays.copyOfRange(src,33,src.length)),"encoder bytes after IHDR unchanged");
            check(int32(out,33)==9&&new String(out,37,4,StandardCharsets.US_ASCII).equals("pHYs"),"pHYs chunk follows IHDR");
            int ppm=int32(out,41);
            check(ppm==int32(out,45)&&out[49]==1,"square pixels, unit metre");
            check(Math.abs(ppm/39.3701-300.0)<0.5,"300 dpi declared: "+ppm/39.3701);
            check(Math.abs(219.2*ppm/1000.0-2588)<0.5,"declared size reproduces the 219.2 mm board");
            CRC32 crc=new CRC32();crc.update(out,37,13);
            check((int)crc.getValue()==int32(out,50),"pHYs CRC");
            BufferedImage back=ImageIO.read(new ByteArrayInputStream(out));
            check(back!=null&&back.getWidth()==37&&back.getHeight()==23,"decodes");
            for(int y=0;y<23;y++)for(int x=0;x<37;x++)check(back.getRGB(x,y)==img.getRGB(x,y),"pixel changed");
        }
        // Fail closed on non-PNG or truncated output.
        try{PngPhysicalSize bad=new PngPhysicalSize(new ByteArrayOutputStream(),10,10);bad.write(new byte[40]);check(false,"accepted a non-PNG");}
        catch(IOException expected){check(expected.getMessage().contains("PNG"),"non-PNG message");}
        try{PngPhysicalSize cut=new PngPhysicalSize(new ByteArrayOutputStream(),10,10);cut.write(src,0,20);cut.finish();check(false,"accepted a truncated PNG");}
        catch(IOException expected){check(expected.getMessage().contains("IHDR"),"truncated message");}
        for(double bad:new double[]{0,-1,Double.NaN,Double.POSITIVE_INFINITY}){
            try{new PngPhysicalSize(new ByteArrayOutputStream(),bad,1);check(false,"accepted density "+bad);}catch(IllegalArgumentException expected){checks++;}
        }
        System.out.println("PASS "+checks+" PNG physical-size assertions");
    }
}
