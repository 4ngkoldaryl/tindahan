package ph.tapat.pos;
import java.net.*;
import java.io.*;
import javax.net.ssl.HttpsURLConnection;
import java.security.cert.Certificate;

final class CatalogHttp {
 static int response=404, calls=0,closed=0;
 static final String code="4807770270055";
 static class Fake extends HttpsURLConnection {
  Fake(URL u){super(u);calls++;}
  public void connect(){}
  public void disconnect(){closed++;}
  public boolean usingProxy(){return false;}
  public String getCipherSuite(){return null;}
  public Certificate[] getLocalCertificates(){return null;}
  public Certificate[] getServerCertificates(){return null;}
  public int getResponseCode()throws IOException{
   if(!url.toString().startsWith("https://world.openfoodfacts.org/api/v3/product/"+code+".json?fields=")
       ||getInstanceFollowRedirects()||getUseCaches()||getConnectTimeout()<1||getReadTimeout()<1
       || !getRequestProperty("User-Agent").contains("Tindahan/1.3.1"))throw new AssertionError();
   if(response==0)throw new UnknownHostException();
   return response;
  }
 }
 public static void main(String[] a)throws Exception{
  URL.setURLStreamHandlerFactory(p->"https".equals(p)?new URLStreamHandler(){
    protected URLConnection openConnection(URL u){return new Fake(u);}
   }:null);
  if(!"".equals(Catalog.lookup(code)))throw new AssertionError();
  try{Catalog.lookup(code);throw new AssertionError();}catch(Catalog.RateLimited ok){}
  if(calls!=1)throw new AssertionError();
  for(int status:new int[]{302,503,0,429}){
   Thread.sleep(1090);
   response=status;
   try{Catalog.lookup(code);throw new AssertionError();}
   catch(IOException e){
    if((e instanceof Catalog.RateLimited)!=(response==429))throw new AssertionError();
    if((e instanceof UnknownHostException)!=(response==0))throw new AssertionError();
   }
  }
  Thread.sleep(1200);
  try{Catalog.lookup(code);throw new AssertionError();}catch(Catalog.RateLimited ok){}
  if(calls!=5||calls!=closed)throw new AssertionError();
  System.out.println("PASS simulated HTTP 404, redirect, 503, DNS failure, 429 and cooldown, local throttle, headers, bounds and cleanup.");
 }
}
