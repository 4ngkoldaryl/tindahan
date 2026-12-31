package ph.tapat.pos;

/** Reject isolated reads and require a gap before counting the same package twice. */
final class StableScan {
 private String candidate="",format="",last="";
 private long first,seen;
 void resetCandidate(){candidate="";format="";}
 boolean accept(String code,String type,long now){
  if(code==null||code.trim().isEmpty()||code.length()>64){
   if(now-seen>850)last="";
   if(now-first>1500)resetCandidate();
   return false;
  }
  seen=now;
  if(last.equals(code)){resetCandidate();return false;}
  if(!code.equals(candidate)||!format.equals(type)||now-first>1500){
   candidate=code;format=type;first=now;return false;
  }
  last=code;resetCandidate();return true;
 }
}
