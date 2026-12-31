package ph.tapat.pos;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

/** Offline by default. --live makes requests only for two public grocery examples. */
public final class CatalogCheck {
 private static final String CODE="4807770270055";
 private static int checks;
 private static void check(boolean ok,String context){
  if(!ok)throw new AssertionError(context);
  checks++;
 }
 private static String read(String code,String body)throws IOException{
  return Catalog.read(code,new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
 }
 private static void rejected(String body,String reason)throws Exception{
  try{read(CODE,body);throw new AssertionError(reason);}
  catch(IOException expected){checks++;}
 }
 private static String found(JSONObject p)throws Exception{
  return new JSONObject().put("product",p).put("result",new JSONObject().put("id","product_found"))
    .put("code",p.getString("code")).toString();
 }
 public static void main(String[] args)throws Exception{
  for(String s:new String[]{"96385074","04252614","036000291452",CODE,"14807770270052"})
   check(Catalog.valid(s),"Expected valid code "+s);
  for(String s:new String[]{null,"","1234","A0000123","00000000","4807770270054","2000000000008",
      "0400000000008","０３６０００２９１４５２"," 4807770270055","4807770270055?x=y","04252613"}){
   check(!Catalog.valid(s),"Unexpected valid code "+s);
   check(Catalog.lookup(s).isEmpty(),"Invalid code must stay local");
  }
  JSONObject p=new JSONObject().put("code",CODE).put("product_name","Noodles")
   .put("product_name_tl","Pansit").put("product_name_en","Pancit\nCanton")
   .put("brands","Lucky Me!, Another").put("quantity","60 g");
  check(read(CODE,found(p)).equals("Lucky Me! Pancit Canton 60 g"),"Concise English label");
  p.put("product_name_en",JSONObject.NULL);
  check(read(CODE,found(p)).equals("Lucky Me! Pansit 60 g"),"Tagalog fallback");
  p.put("product_name_tl","   ").put("product_name","Lucky Me Noodles 60g");
  check(read(CODE,found(p)).equals("Lucky Me Noodles 60g"),"No repeated brand or size");
  p.put("product_name","A very long product name that would exceed the limit for a saved product");
  String clipped=read(CODE,found(p));
  check(clipped.length()<=55 && clipped.endsWith("… 60 g"),"Bounded proposal");
  p.put("product_name",JSONObject.NULL);
  check(read(CODE,found(p)).isEmpty(),"No guessed title");
  p.put("code","0036000291452").put("product_name","Cookies").put("brands","").put("quantity","100");
  check(read("036000291452",found(p)).equals("Cookies"),"Normalized UPC and unitless quantity");
  check(read(CODE,"{\"result\":{\"id\":\"product_not_found\"}}").isEmpty(),"Missing record");
  rejected(found(p),"Mismatched code");
  rejected("{}","Unexpected response");
  rejected("service unavailable","Malformed response");
  rejected(new String(new char[32769]),"Oversized response");
  System.out.println("PASS "+checks+" offline catalog checks");
  if(args.length==1 && "--live".equals(args[0])){
   for(String code:new String[]{CODE,"4807770274596"}){
    String name=Catalog.lookup(code);
    check(!name.isEmpty() && name.length()<=55,"Live lookup for "+code);
    System.out.println("Open Food Facts contributors (ODbL) "+code+" → "+name);
    Thread.sleep(1100);
   }
  }
 }
}
