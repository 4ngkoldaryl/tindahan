package ph.tapat.pos;
import java.io.*;
import java.util.*;
import java.security.SecureRandom;
import javax.crypto.*;
import javax.crypto.spec.*;
final class Vault{
 static final int MAX=12582912;
 private static Cipher cipher(int op,char[] pin,byte[] salt,byte[] nonce)throws Exception{
  PBEKeySpec key=new PBEKeySpec(pin,salt,600000,256);
  try{
   byte[] bytes=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(key).getEncoded();
   Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
   c.init(op,new SecretKeySpec(bytes,"AES"),new GCMParameterSpec(128,nonce));Arrays.fill(bytes,(byte)0);return c;
  }finally{key.clearPassword();Arrays.fill(pin,'\0');}
 }
 static byte[] encode(String data,char[] pin)throws Exception{
  byte[] salt=new byte[16],nonce=new byte[12],raw=data.getBytes("UTF-8");
  Book.require(raw.length<=MAX,"Backup is too large.");SecureRandom rand=new SecureRandom();rand.nextBytes(salt);rand.nextBytes(nonce);
  ByteArrayOutputStream out=new ByteArrayOutputStream();out.write(new byte[]{84,80,84,1});out.write(salt);out.write(nonce);
  out.write(cipher(Cipher.ENCRYPT_MODE,pin,salt,nonce).doFinal(raw));return out.toByteArray();
 }
 static String decode(InputStream src,char[] pin)throws Exception{
  DataInputStream in=new DataInputStream(src);if(in.readInt()!=0x54505401)throw new IOException();
  byte[] salt=new byte[16],nonce=new byte[12];in.readFully(salt);in.readFully(nonce);
  ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[16384];int n;
  while((n=in.read(b))!=-1){if(out.size()+n>MAX+16)throw new IOException();out.write(b,0,n);}
  String data=new String(cipher(Cipher.DECRYPT_MODE,pin,salt,nonce).doFinal(out.toByteArray()),"UTF-8");
  Book.validate(data);return data;
 }
}
