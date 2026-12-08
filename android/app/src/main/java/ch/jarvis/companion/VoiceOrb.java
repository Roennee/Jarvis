package ch.jarvis.companion;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;

final class VoiceOrb extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RadialGradient glow = new RadialGradient(0, 0, 70,
        new int[]{0xffa4ecd7, 0xff356959, 0x00243c34}, new float[]{0, .42f, 1f},
        Shader.TileMode.CLAMP);
    private boolean active, processing, ready;

    VoiceOrb(Context context) {
        super(context);
        setFocusable(true);
        show(false, false, false);
    }

    void show(boolean active, boolean processing, boolean ready) {
        this.active = active;
        this.processing = processing;
        this.ready = ready;
        setContentDescription(active ? "Zuhören beenden" : ready ? "Wunsch ausführen"
            : processing ? "Wird verarbeitet" : "Sprechen");
        invalidate();
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName(Button.class.getName());
    }

    @Override protected void onDraw(Canvas canvas) {
        canvas.save();
        canvas.translate(getWidth()/2f, getHeight()/2f);
        float scale = Math.min(getWidth(),getHeight())/160f;
        canvas.scale(scale,scale);
        if(active){
            float pulse=1f+.09f*(float)Math.sin(SystemClock.uptimeMillis()/430d);
            canvas.save();
            canvas.scale(pulse,pulse);
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(glow);
            canvas.drawCircle(0,0,70,paint);
            paint.setShader(null);
            canvas.restore();
            if(isShown())postInvalidateOnAnimation();
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(0xff41564e);
        if(!active)canvas.drawCircle(0,0,30,paint);
        paint.setColor(0xffd3f7ea);
        if(active)canvas.drawRoundRect(-7,-7,7,7,2,2,paint);
        else if(ready){
            canvas.drawLine(-7,0,-2,5,paint);
            canvas.drawLine(-2,5,8,-6,paint);
        }else if(processing)canvas.drawLine(-6,0,6,0,paint);
        else{
            canvas.drawRoundRect(-4,-10,4,3,4,4,paint);
            canvas.drawArc(-8,-7,8,8,0,180,false,paint);
            canvas.drawLine(0,9,0,13,paint);
        }
        canvas.restore();
    }
}
