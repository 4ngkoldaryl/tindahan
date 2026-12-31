package ph.tapat.pos;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Locale;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONException;
import org.json.JSONObject;

/** Optional, one-code-at-a-time suggestions from Open Food Facts contributors (ODbL).
 * Call only from a worker after consent. No store data, logs or persistent cache. */
final class Catalog {
 private Catalog() {}
 private static final String BASE="https://world.openfoodfacts.org/api/v3/product/";
 private static final String FIELDS=".json?fields=code,product_name,product_name_en,product_name_tl,brands,quantity";
 private static final String CLIENT="Tindahan/1.3.1 (Android; ph.tapat.pos)";
 private static long nextRequest=System.nanoTime();

 static final class RateLimited extends IOException {
  private static final long serialVersionUID=1L;
  RateLimited(){super("Too many lookups. Try again later.");}
 }

 static boolean valid(String code){return !publicCode(code).isEmpty();}

 // Accept public GTINs only. Exclude common GS1 restricted-circulation prefixes
 // used on internal labels and scales. Never interpret arbitrary scanner text as a URL.
 private static String publicCode(String s){
  if(s==null || !(s.length()==8 || s.length()==12 || s.length()==13 || s.length()==14)
       || !s.matches("[0-9]+") || s.matches("0+"))return "";
  if(s.length()==8){
   if(!s.startsWith("0") && !s.startsWith("2") && checksum(s))return s;
   if(!s.startsWith("0") && !s.startsWith("1"))return "";
   // UPC-E encodes its check digit against the expanded UPC-A.
   char digit=s.charAt(6);
   if(digit<='2')s=s.substring(0,3)+digit+"0000"+s.substring(3,6)+s.charAt(7);
   else if(digit=='3')s=s.substring(0,4)+"00000"+s.substring(4,6)+s.charAt(7);
   else if(digit=='4')s=s.substring(0,5)+"00000"+s.substring(5,6)+s.charAt(7);
   else s=s.substring(0,6)+"0000"+digit+s.charAt(7);
  }
  if(!checksum(s))return "";
  String ean=s.length()==12?"0"+s:s.substring(s.length()-13);
  if(ean.startsWith("02") || ean.startsWith("04") || ean.startsWith("2")
      || ean.startsWith("0000000"))return "";
  return s;
 }

 private static boolean checksum(String s){
  int sum=0,weight=1;
  for(int i=s.length()-1;i>=0;i--){
   sum+=(s.charAt(i)-'0')*weight;
   weight=4-weight;
  }
  return sum%10==0;
 }

 private static synchronized void reserve()throws RateLimited{
  long now=System.nanoTime();
  if(now-nextRequest<0)throw new RateLimited();
  nextRequest=now+1_000_000_000L;
 }

 private static synchronized void backoff(int seconds){
  long until=System.nanoTime()+Math.max(60,seconds)*1_000_000_000L;
  if(until-nextRequest>0)nextRequest=until;
 }

 static String lookup(String code)throws IOException{
  String gtin=publicCode(code);
  if(gtin.isEmpty())return "";
  reserve();
  HttpsURLConnection c=(HttpsURLConnection)new URL(BASE+gtin+FIELDS).openConnection();
  try{
   c.setInstanceFollowRedirects(false);
   c.setUseCaches(false);
   c.setConnectTimeout(5000);
   c.setReadTimeout(6000);
   c.setRequestProperty("User-Agent",CLIENT);
   c.setRequestProperty("Accept","application/json");
   int status=c.getResponseCode();
   if(status==404)return "";
   if(status==429){
    backoff(c.getHeaderFieldInt("Retry-After",60));
    throw new RateLimited();
   }
   if(status!=200)throw new IOException("Product service unavailable.");
   try(InputStream input=c.getInputStream()){
    return read(gtin,input);
   }
  }finally{c.disconnect();}
 }

 static String read(String gtin,InputStream input)throws IOException{
  byte[] buffer=new byte[2048];
  ByteArrayOutputStream body=new ByteArrayOutputStream();
  for(int n;(n=input.read(buffer))!=-1;){
   if(body.size()+n>32768)throw new IOException("Product response too large.");
   body.write(buffer,0,n);
  }
  try{
   JSONObject data=new JSONObject(body.toString("UTF-8"));
   JSONObject result=data.getJSONObject("result");
   String id=result.getString("id");
   if("product_not_found".equals(id))return "";
   if(!"product_found".equals(id))throw new IOException("Unknown product response.");
   JSONObject product=data.getJSONObject("product");
   // The service normalizes UPC-A to a zero-padded EAN. Reject substitutes.
   if(!valid(gtin)||!same(gtin,data.getString("code"))||!same(gtin,product.getString("code")))
    throw new IOException("Product code mismatch.");
   return label(product);
  }catch(JSONException e){throw new IOException("Invalid product response.",e);}
 }

 // Only accept an exact GTIN or its standard zero-padded representation.
 private static boolean same(String requested,String returned){
  if(!returned.matches("[0-9]{8}|[0-9]{12,14}"))return false;
  if(requested.equals(returned))return true;
  String longer=requested.length()>returned.length()?requested:returned;
  String shorter=requested.length()>returned.length()?returned:requested;
  return longer.endsWith(shorter)&&longer.substring(0,longer.length()-shorter.length()).matches("0+");
 }
 private static String field(JSONObject p,String key){
  Object raw=p.opt(key);
  if(!(raw instanceof String))return "";
  String value=((String)raw).replaceAll("[\\p{Cc}\\p{Cf}\\p{Z}]+"," ").trim();
  return value.equalsIgnoreCase("null")?"":value;
 }

 private static String simplify(String value){
  return value.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]","");
 }

 private static String label(JSONObject p){
  String name=field(p,"product_name_en");
  if(name.isEmpty())name=field(p,"product_name_tl");
  if(name.isEmpty())name=field(p,"product_name");
  if(simplify(name).isEmpty())return "";
  String brand=field(p,"brands").split(",",2)[0].trim();
  String size=field(p,"quantity").replaceFirst("([0-9] *[a-zA-Z]+) +[e℮]$","$1");
  String simple=simplify(name);
  if(!size.isEmpty() && size.length()<=16 && !simple.contains(simplify(size))
      && !size.matches("[0-9., ]+"))size=" "+size;
  else size="";
  if(!brand.isEmpty() && !simple.contains(simplify(brand)) && brand.length()+1+name.length()+size.length()<=55)
   name=brand+" "+name;
  int room=55-size.length();
  if(name.length()>room){
   int end=room-1;
   if(Character.isHighSurrogate(name.charAt(end-1)))end--;
   name=name.substring(0,end).trim()+"…";
  }
  return name+size;
 }
}
