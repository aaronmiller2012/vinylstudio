package com.halftonestudio;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;

/**
 * 582: writes the PNG {@code pHYs} chunk (pixels per metre) right after IHDR, so a viewer or
 * printer opens the artwork document at its physical board size instead of guessing 72/96 dpi.
 * Android's PNG encoder writes no pHYs. The stream passes the encoder's bytes through
 * unchanged; it only inserts the 21-byte chunk once the 8-byte signature and the 25-byte
 * IHDR chunk have been written, and fails closed on anything that is not a PNG.
 */
final class PngPhysicalSize extends FilterOutputStream {
    private static final byte[] SIGNATURE={(byte)0x89,'P','N','G','\r','\n',0x1a,'\n'};
    private static final int HEAD=8+25; // signature + IHDR (length, type, 13 data bytes, CRC)
    private final byte[] head=new byte[HEAD];
    private final int pxPerMetreX,pxPerMetreY;
    private int seen;

    /** @param pixelsPerMm the encoded image's pixels per physical millimetre on each axis */
    PngPhysicalSize(OutputStream out,double pixelsPerMmX,double pixelsPerMmY){
        super(out);
        if(!(pixelsPerMmX>0)||!(pixelsPerMmY>0)||!Double.isFinite(pixelsPerMmX)||!Double.isFinite(pixelsPerMmY))
            throw new IllegalArgumentException("Invalid PNG pixel density");
        pxPerMetreX=(int)Math.round(pixelsPerMmX*1000.0);
        pxPerMetreY=(int)Math.round(pixelsPerMmY*1000.0);
    }

    @Override public void write(int b) throws IOException { write(new byte[]{(byte)b},0,1); }

    @Override public void write(byte[] b,int off,int len) throws IOException {
        if(off<0||len<0||off+len>b.length)throw new IndexOutOfBoundsException();
        if(seen>=HEAD){out.write(b,off,len);return;}
        int take=Math.min(len,HEAD-seen);
        System.arraycopy(b,off,head,seen,take);seen+=take;
        if(seen==HEAD){
            for(int i=0;i<SIGNATURE.length;i++)if(head[i]!=SIGNATURE[i])throw new IOException("Encoder did not write a PNG");
            if(head[12]!='I'||head[13]!='H'||head[14]!='D'||head[15]!='R'||int32(head,8)!=13)
                throw new IOException("PNG does not start with IHDR");
            out.write(head,0,HEAD);
            out.write(chunk());
        }
        if(len>take)out.write(b,off+take,len-take);
    }

    @Override public void flush() throws IOException {
        if(seen>0&&seen<HEAD)throw new IOException("PNG ended before IHDR");
        out.flush();
    }

    /** Ensures the encoder wrote at least the PNG header; the caller closes the target. */
    void finish() throws IOException {
        if(seen<HEAD)throw new IOException("PNG ended before IHDR");
        out.flush();
    }

    private byte[] chunk(){
        byte[] c=new byte[4+4+9+4];
        put32(c,0,9);
        System.arraycopy("pHYs".getBytes(StandardCharsets.US_ASCII),0,c,4,4);
        put32(c,8,pxPerMetreX);put32(c,12,pxPerMetreY);c[16]=1; // unit: metre
        CRC32 crc=new CRC32();crc.update(c,4,4+9);
        put32(c,17,(int)crc.getValue());
        return c;
    }
    private static void put32(byte[] b,int at,int v){b[at]=(byte)(v>>>24);b[at+1]=(byte)(v>>>16);b[at+2]=(byte)(v>>>8);b[at+3]=(byte)v;}
    private static int int32(byte[] b,int at){return (b[at]&255)<<24|(b[at+1]&255)<<16|(b[at+2]&255)<<8|(b[at+3]&255);}
}
