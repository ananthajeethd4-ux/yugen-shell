package dev.revaaa.shell;
import android.content.Context;
import android.graphics.*;
import android.view.View;
final class Glyph extends View{
    private final String type;private final int color;private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    Glyph(Context c,String type){this(c,type,Ui.FG);} Glyph(Context c,String type,int color){super(c);this.type=type;this.color=color;setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}
    @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);canvas.save();canvas.translate(getPaddingLeft(),getPaddingTop());canvas.scale((getWidth()-getPaddingLeft()-getPaddingRight())/32f,(getHeight()-getPaddingTop()-getPaddingBottom())/32f);p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        Path q=new Path();
        switch(type){
            case "ai":q.moveTo(15,3);q.quadTo(15,13,5,15);q.quadTo(15,17,15,27);q.quadTo(17,17,27,15);q.quadTo(17,13,15,3);canvas.drawPath(q,p);break;
            case "git":canvas.drawCircle(9,6,3,p);canvas.drawCircle(9,26,3,p);canvas.drawCircle(23,9,3,p);canvas.drawLine(9,9,9,23,p);q.moveTo(23,12);q.cubicTo(23,20,9,15,9,22);canvas.drawPath(q,p);break;
            case "shell":q.moveTo(5,8);q.lineTo(13,16);q.lineTo(5,24);canvas.drawPath(q,p);canvas.drawLine(17,24,27,24,p);break;
            case "camera":q.moveTo(4,9);q.lineTo(11,9);q.lineTo(13,5);q.lineTo(20,5);q.lineTo(22,9);q.lineTo(28,9);q.lineTo(28,27);q.lineTo(4,27);q.close();canvas.drawPath(q,p);canvas.drawCircle(16,18,5,p);break;
            case "files":q.moveTo(4,7);q.lineTo(13,7);q.lineTo(17,11);q.lineTo(28,11);q.lineTo(28,26);q.lineTo(4,26);q.close();canvas.drawPath(q,p);break;
            case "wifi":canvas.drawArc(2,4,30,29,220,100,false,p);canvas.drawArc(7,10,25,29,220,100,false,p);canvas.drawArc(12,16,20,28,220,100,false,p);canvas.drawCircle(16,25,1,p);break;
            case "bluetooth":q.moveTo(16,3);q.lineTo(16,29);q.lineTo(24,21);q.lineTo(7,7);q.moveTo(7,25);q.lineTo(24,11);q.lineTo(16,3);canvas.drawPath(q,p);break;
            case "focus":canvas.drawCircle(16,16,10,p);canvas.drawCircle(16,16,4,p);canvas.drawLine(16,2,16,6,p);canvas.drawLine(16,26,16,30,p);canvas.drawLine(2,16,6,16,p);canvas.drawLine(26,16,30,16,p);break;
            case "sun":canvas.drawCircle(16,16,6,p);for(int j=0;j<8;j++){double a=j*Math.PI/4;canvas.drawLine((float)(16+9*Math.cos(a)),(float)(16+9*Math.sin(a)),(float)(16+13*Math.cos(a)),(float)(16+13*Math.sin(a)),p);}break;
            case "battery":canvas.drawRoundRect(3,8,26,24,3,3,p);canvas.drawLine(29,13,29,19,p);canvas.drawLine(7,16,21,16,p);break;
            case "lock":canvas.drawRoundRect(6,14,26,29,3,3,p);canvas.drawArc(10,3,22,21,180,180,false,p);canvas.drawLine(10,12,10,14,p);canvas.drawLine(22,12,22,14,p);canvas.drawCircle(16,21,2,p);break;
            case "gear":canvas.drawCircle(16,16,9,p);canvas.drawCircle(16,16,3,p);for(int j=0;j<8;j++){double a=j*Math.PI/4;canvas.drawLine((float)(16+9*Math.cos(a)),(float)(16+9*Math.sin(a)),(float)(16+13*Math.cos(a)),(float)(16+13*Math.sin(a)),p);}break;
            case "mic":canvas.drawRoundRect(11,3,21,21,5,5,p);canvas.drawArc(7,7,25,26,0,180,false,p);canvas.drawLine(16,26,16,30,p);canvas.drawLine(11,30,21,30,p);break;
            case "moon":q.moveTo(22,4);q.cubicTo(7,0,1,16,11,26);q.cubicTo(19,34,29,23,29,17);q.cubicTo(17,21,11,9,22,4);canvas.drawPath(q,p);break;
            case "radio":canvas.drawCircle(16,16,3,p);canvas.drawArc(6,6,26,26,-58,116,false,p);canvas.drawArc(6,6,26,26,122,116,false,p);canvas.drawArc(1,1,31,31,-58,116,false,p);canvas.drawArc(1,1,31,31,122,116,false,p);break;
            case "signal":canvas.drawLine(5,26,5,21,p);canvas.drawLine(12,26,12,15,p);canvas.drawLine(19,26,19,10,p);canvas.drawLine(26,26,26,4,p);break;
            case "plane":q.moveTo(16,3);q.lineTo(18,13);q.lineTo(29,21);q.lineTo(29,24);q.lineTo(18,20);q.lineTo(18,27);q.lineTo(21,30);q.lineTo(11,30);q.lineTo(14,27);q.lineTo(14,20);q.lineTo(3,24);q.lineTo(3,21);q.lineTo(14,13);q.close();canvas.drawPath(q,p);break;
            case "torch":q.moveTo(10,3);q.lineTo(22,3);q.lineTo(22,10);q.lineTo(19,15);q.lineTo(19,28);q.lineTo(13,28);q.lineTo(13,15);q.lineTo(10,10);q.close();canvas.drawPath(q,p);canvas.drawLine(10,8,22,8,p);break;
            case "rotate":canvas.drawArc(5,5,27,27,35,145,false,p);canvas.drawArc(5,5,27,27,215,145,false,p);q.moveTo(5,12);q.lineTo(5,6);q.lineTo(11,6);q.moveTo(27,20);q.lineTo(27,26);q.lineTo(21,26);canvas.drawPath(q,p);break;
            case "sound":q.moveTo(4,12);q.lineTo(10,12);q.lineTo(17,6);q.lineTo(17,26);q.lineTo(10,20);q.lineTo(4,20);q.close();canvas.drawPath(q,p);canvas.drawArc(13,8,26,24,-70,140,false,p);canvas.drawArc(10,3,31,29,-65,130,false,p);break;
            case "pin":q.moveTo(16,29);q.cubicTo(7,19,5,16,7,10);q.cubicTo(10,1,22,1,25,10);q.cubicTo(27,16,25,19,16,29);canvas.drawPath(q,p);canvas.drawCircle(16,12,3,p);break;
            case "eye":q.moveTo(3,16);q.quadTo(16,2,29,16);q.quadTo(16,30,3,16);canvas.drawPath(q,p);canvas.drawCircle(16,16,4,p);break;
            case "contrast":canvas.drawCircle(16,16,12,p);p.setStyle(Paint.Style.FILL);canvas.drawArc(4,4,28,28,-90,180,true,p);p.setStyle(Paint.Style.STROKE);break;
            case "nfc":canvas.drawRoundRect(4,4,28,28,4,4,p);q.moveTo(10,22);q.lineTo(10,10);q.lineTo(22,22);q.lineTo(22,10);canvas.drawPath(q,p);break;
            case "cast":q.moveTo(3,9);q.lineTo(3,4);q.lineTo(28,4);q.lineTo(28,25);q.lineTo(16,25);canvas.drawPath(q,p);canvas.drawArc(-10,12,16,38,-90,90,false,p);canvas.drawArc(-5,17,11,33,-90,90,false,p);canvas.drawCircle(3,25,1,p);break;
            case "share":canvas.drawCircle(8,16,3,p);canvas.drawCircle(24,7,3,p);canvas.drawCircle(24,25,3,p);canvas.drawLine(11,14,21,8,p);canvas.drawLine(11,18,21,24,p);break;
            case "capture":q.moveTo(4,12);q.lineTo(4,4);q.lineTo(12,4);q.moveTo(20,4);q.lineTo(28,4);q.lineTo(28,12);q.moveTo(28,20);q.lineTo(28,28);q.lineTo(20,28);q.moveTo(12,28);q.lineTo(4,28);q.lineTo(4,20);canvas.drawPath(q,p);canvas.drawCircle(16,16,4,p);break;
            case "record":canvas.drawCircle(16,16,12,p);p.setStyle(Paint.Style.FILL);canvas.drawCircle(16,16,5,p);p.setStyle(Paint.Style.STROKE);break;
            case "previous":q.moveTo(23,7);q.lineTo(10,16);q.lineTo(23,25);q.close();canvas.drawPath(q,p);canvas.drawLine(7,7,7,25,p);break;
            case "play":q.moveTo(9,6);q.lineTo(25,16);q.lineTo(9,26);q.close();canvas.drawPath(q,p);break;
            case "next":q.moveTo(9,7);q.lineTo(22,16);q.lineTo(9,25);q.close();canvas.drawPath(q,p);canvas.drawLine(25,7,25,25,p);break;
            case "power":canvas.drawArc(5,5,27,27,-50,280,false,p);canvas.drawLine(16,2,16,15,p);break;
            case "phone":q.moveTo(7,4);q.lineTo(13,9);q.lineTo(10,14);q.quadTo(13,20,19,23);q.lineTo(24,19);q.lineTo(29,24);q.quadTo(25,31,19,28);q.quadTo(5,22,4,8);q.quadTo(4,5,7,4);canvas.drawPath(q,p);break;
        }canvas.restore();
    }
}
