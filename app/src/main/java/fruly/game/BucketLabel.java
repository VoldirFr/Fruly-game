package fruly.game;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.opengl.GLES20;
import android.opengl.GLUtils;

/** Each preview and the track have their own GL context and texture unit zero. */
final class BucketLabel {
    private BucketLabel() {}

    static void load(Resources resources) {
        int[] id=new int[1];
        GLES20.glGenTextures(1,id,0);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        int target=GLES20.GL_TEXTURE_2D;
        GLES20.glBindTexture(target,id[0]);
        GLES20.glTexParameteri(target,GLES20.GL_TEXTURE_WRAP_S,GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(target,GLES20.GL_TEXTURE_WRAP_T,GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(target,GLES20.GL_TEXTURE_MAG_FILTER,GLES20.GL_LINEAR);
        GLES20.glTexParameteri(target,GLES20.GL_TEXTURE_MIN_FILTER,GLES20.GL_LINEAR_MIPMAP_LINEAR);
        BitmapFactory.Options opts=new BitmapFactory.Options();
        opts.inScaled=false;
        Bitmap image=BitmapFactory.decodeResource(resources,R.raw.fruly_label,opts);
        GLUtils.texImage2D(target,0,image,0);
        image.recycle();
        GLES20.glGenerateMipmap(target);
    }
}
