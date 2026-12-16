package io.github.seitomoyi.hyperpush;
import android.content.Context;
import android.view.View;
import android.graphics.*;

final class Glyph extends View {
    final int kind;
    final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    Glyph(Context context,int kind,int color) {
        super(context);this.kind=kind;
        pen.setColor(color); pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeWidth(1.85f);pen.setStrokeJoin(Paint.Join.ROUND);pen.setStrokeCap(Paint.Cap.ROUND);
    }
    @Override protected void onDraw(Canvas c){
        if(kind==4){c.translate(getWidth()*.22f,getHeight()*.22f);c.scale(.56f,.56f);}
        c.scale(getWidth()/24f,getHeight()/24f);
        switch(kind) {
        case 0:
            c.drawRoundRect(2,3,22,21,6,6,pen);
            Path wave=new Path();wave.moveTo(5,12);wave.lineTo(9,12);wave.lineTo(11,8);
            wave.lineTo(14,16);wave.lineTo(16,12);wave.lineTo(19,12);c.drawPath(wave,pen);break;
        case 1:
            for(int x:new int[]{3,14})for(int y:new int[]{3,14})c.drawRoundRect(x,y,x+7,y+7,2,2,pen);
            break;
        case 2:
            c.drawCircle(12,12,9,pen);c.drawLine(12,7,12,12,pen);c.drawLine(12,12,16,14,pen);break;
        case 3:
            for(int n=0;n<3;n++){int y=5+7*n,x=n==1?16:8;
                c.drawCircle(x,y,2.3f,pen);c.drawLine(3,y,x-3,y,pen);c.drawLine(x+3,y,21,y,pen);}
            break;
        default:
            c.drawArc(4,4,20,20,-40,298,false,pen);c.drawLine(18,3,18,8,pen);c.drawLine(18,8,13,8,pen);
        }
    }
}
