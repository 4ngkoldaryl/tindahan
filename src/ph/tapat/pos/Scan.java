package ph.tapat.pos;
import android.app.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.graphics.Color;
import android.hardware.Camera;
import android.media.*;
import android.content.Intent;
import java.util.*;
import java.util.concurrent.*;
import com.google.zxing.*;
import com.google.zxing.common.HybridBinarizer;

public final class Scan extends Activity implements SurfaceHolder.Callback{
 Camera cam;SurfaceView preview;TextView status;Button done;boolean multiple,closed;
 volatile boolean reading;final StableScan readerGate=new StableScan();
 ToneGenerator beep;
 ArrayList<String> codes=new ArrayList<>();boolean firstRetail;
 ExecutorService worker=Executors.newSingleThreadExecutor();
 public void onCreate(Bundle b){
  super.onCreate(b);multiple=getIntent().getBooleanExtra("repeat",false);
  LinearLayout layout=new LinearLayout(this);layout.setOrientation(1);layout.setBackgroundColor(0xff102d26);
  layout.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  status=new TextView(this);status.setTextSize(18);status.setTextColor(Color.WHITE);status.setPadding(32,42,32,42);
  status.setText(multiple?"Hold one barcode steady. Move it away before repeating.":"Hold one barcode steady until the beep.");
  layout.addView(status,-1,-2);preview=new SurfaceView(this);preview.getHolder().addCallback(this);layout.addView(preview,new LinearLayout.LayoutParams(-1,0,1));
  done=new Button(this);done.setText("Cancel scan");done.setTextSize(18);done.setMinHeight((int)(66*getResources().getDisplayMetrics().density));done.setOnClickListener(v->finishScan());layout.addView(done,-1,-2);
  setContentView(layout);try{beep=new ToneGenerator(AudioManager.STREAM_MUSIC,65);}catch(Exception ignored){}
 }
 void finishScan(){if(closed)return;closed=true;if(!codes.isEmpty())setResult(RESULT_OK,new Intent().putStringArrayListExtra("codes",codes).putExtra("retail",firstRetail));finish();}
 void accept(Result result){
  String code=result==null?null:result.getText();
  reading=false;if(closed||cam==null)return;
  if(!readerGate.accept(code,result==null?"":result.getBarcodeFormat().name(),SystemClock.elapsedRealtime()))return;
  if(codes.isEmpty()){
   BarcodeFormat fmt=result.getBarcodeFormat();
   firstRetail=fmt==BarcodeFormat.EAN_13||fmt==BarcodeFormat.EAN_8||fmt==BarcodeFormat.UPC_A||fmt==BarcodeFormat.UPC_E||fmt==BarcodeFormat.ITF&&code.length()==14;
  }
  codes.add(code);
  if(beep!=null)beep.startTone(ToneGenerator.TONE_PROP_BEEP,110);
  if(!multiple){finishScan();return;}
  status.setText("Scanned "+codes.size()+"   ·   "+code+"\nMove the barcode away to scan again.");
  done.setText("Review scans ("+codes.size()+")");if(codes.size()>=100)finishScan();
 }
 void start(){
  if(cam!=null||closed||!preview.getHolder().getSurface().isValid())return;
  try{
   cam=Camera.open();Camera.Parameters p=cam.getParameters();
   if(p.getSupportedFocusModes().contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE))p.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);
   Camera.Size best=null;for(Camera.Size s:p.getSupportedPreviewSizes())if(s.width<=1280&&(best==null||best.width<s.width))best=s;
   if(best!=null)p.setPreviewSize(best.width,best.height);
   cam.setParameters(p);cam.setDisplayOrientation(90);cam.setPreviewDisplay(preview.getHolder());
   Camera.Size s=cam.getParameters().getPreviewSize();
   cam.setPreviewCallback((bytes,c)->{
    if(reading||closed||bytes==null)return;reading=true;
    worker.execute(()->{
     Result result=null;
     try{
      PlanarYUVLuminanceSource lum=new PlanarYUVLuminanceSource(bytes,s.width,s.height,0,0,s.width,s.height,false);
      MultiFormatReader reader=new MultiFormatReader();
      Map<DecodeHintType,Object> opts=new EnumMap<>(DecodeHintType.class);
      opts.put(DecodeHintType.POSSIBLE_FORMATS,Arrays.asList(BarcodeFormat.EAN_13,BarcodeFormat.EAN_8,BarcodeFormat.UPC_A,BarcodeFormat.UPC_E,BarcodeFormat.CODE_128,BarcodeFormat.CODE_39,BarcodeFormat.ITF));
      try{result=reader.decode(new BinaryBitmap(new HybridBinarizer(lum)),opts);}
      catch(NotFoundException miss){
       byte[] rotated=new byte[s.height*s.width];for(int y=0;y<s.height;y++)for(int x=0;x<s.width;x++)rotated[x*s.height+s.height-1-y]=bytes[y*s.width+x];
       result=reader.decode(new BinaryBitmap(new HybridBinarizer(new PlanarYUVLuminanceSource(rotated,s.height,s.width,0,0,s.height,s.width,false))),opts);
      }
     }catch(Exception ignored){}
     Result finalValue=result;runOnUiThread(()->accept(finalValue));
    });
   });cam.startPreview();
  }catch(Exception e){stopCamera();status.setText("Camera unavailable. Go back and use manual entry.");}
 }
 void stopCamera(){readerGate.resetCandidate();if(cam!=null){try{cam.setPreviewCallback(null);cam.stopPreview();}finally{cam.release();cam=null;}}}
 public void surfaceCreated(SurfaceHolder h){start();}
 public void surfaceChanged(SurfaceHolder h,int f,int w,int v){}
 public void surfaceDestroyed(SurfaceHolder h){stopCamera();}
 protected void onPause(){stopCamera();super.onPause();}
 protected void onResume(){super.onResume();start();}
 protected void onDestroy(){closed=true;worker.shutdownNow();if(beep!=null)beep.release();super.onDestroy();}
}
