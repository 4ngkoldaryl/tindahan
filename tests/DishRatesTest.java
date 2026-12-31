package ph.tapat.pos;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Collections;
import org.json.JSONObject;
import static ph.tapat.pos.Book.*;

public class DishRatesTest {
    private static int checks;
    private static String disk;
    private static boolean writeFails;

    private static void ok(boolean condition,String label) {
        if (!condition) throw new AssertionError(label);
        checks++;
    }

    private static Book open(String raw) throws Exception {
        return new Book(raw,data -> {
            if (writeFails) throw new IOException();
            disk = data;
        });
    }

    private static void rejected(Change change,String label) throws Exception {
        try {
            change.run();
            throw new AssertionError(label);
        } catch (IllegalArgumentException expected) { checks++; }
    }

    private static void badBackup(int index,String key,Object value) throws Exception {
        JSONObject save = new JSONObject(disk);
        save.getJSONArray("items").getJSONObject(index).put(key,value);
        rejected(() -> open(save.toString()), "Invalid backup accepted: "+key+"="+value);
    }

    private static boolean hasRate(Book b,int i,int markup,long step) throws Exception {
        return b.item(i).getInt("dishMarkup")==markup && b.item(i).getLong("dishStep")==step;
    }

    public static void main(String[] args) throws Exception {
        Book b=open(null);
        b.setup("Test store");
        b.setMode(2);
        b.product(-1,"Water","",0,2000,1,4,0,0,4,5000,"","");
        b.cook(-1,"Stew",10,30000,4500,2300,7000,3,"Meat = 300","",false,40,50);
        ok(hasRate(open(disk),1,40,50), "Recipe-only settings lost");
        ok(b.stock(1)==0&&!b.listed(1), "Recipe changed stock");
        ok(b.item(1).getLong("price")==4500, "Custom regular price overwritten");
        b.cook(-1,"Rice",10,10000,1100,0,0,3,"","",true,0,1);
        ok(hasRate(open(disk),2,0,1), "Zero markup or centavo step lost");
        b.cook(1,"Stew",10,30000,4500,2300,7000,3,"Meat = 300","",true,500,100);
        ok(b.stock(1)==20&&b.listed(1)&&hasRate(open(disk),1,500,100), "Batch pricing not saved");
        b.hold(Collections.singletonList(new Line(1,2,4500)),"Table 1","Eating");
        int events=b.history().length();
        b.setMode(1);
        b.cook(1,"Stew",10,30000,3900,2300,7000,3,"Meat = 300","",false,30,50);
        ok(b.history().length()==events&&b.stock(1)==20, "Editing recipe added stock or expense");
        ok(b.order(0).get(0).price==4500&&b.item(1).getLong("price")==3900, "Order price changed");
        ok(b.item(1).getLong("half")==2300&&b.item(1).getLong("large")==7000, "Size prices changed");
        ok(hasRate(b,1,30,50)&&hasRate(b,2,0,1), "Rates shared between dishes");
        ok(!b.item(0).has("dishMarkup")&&!b.item(0).has("dishStep"), "Grocery item modified");
        byte[] backup=Vault.encode(disk,"test-password-123".toCharArray());
        Book restored=open(Vault.decode(new ByteArrayInputStream(backup),"test-password-123".toCharArray()));
        ok(hasRate(restored,1,30,50)&&hasRate(restored,2,0,1), "Rates lost on backup restore");

        String before=disk;
        rejected(() -> b.cook(1,"Stew",10,30000,4500,0,0,3,"","",true,-1,1), "Negative markup accepted");
        rejected(() -> b.cook(1,"Stew",10,30000,4500,0,0,3,"","",true,501,1), "Markup above 500 accepted");
        rejected(() -> b.cook(1,"Stew",10,30000,4500,0,0,3,"","",true,20,10), "Unknown step accepted");
        ok(before.equals(disk)&&hasRate(b,1,30,50), "Invalid pricing changed records");
        writeFails=true;
        try {
            b.cook(1,"Stew",10,30000,4500,0,0,3,"","",true,75,1);
            throw new AssertionError("Expected write error");
        } catch (IOException expected) {
            ok(before.equals(disk)&&hasRate(b,1,30,50)&&b.stock(1)==20, "Partial write on failure");
        } finally {writeFails=false;}
        for(Object v : new Object[]{-1,501,4294967321L,10.5,"25",JSONObject.NULL,null})
            badBackup(1,"dishMarkup",v);
        for(Object v : new Object[]{0,10,4294967297L,1.5,"100",JSONObject.NULL,null})
            badBackup(1,"dishStep",v);
        badBackup(0,"dishStep",1);

        JSONObject legacy=new JSONObject(before);
        JSONObject item=legacy.getJSONArray("items").getJSONObject(1);
        item.remove("dishMarkup");
        item.remove("dishStep");
        Book old=open(legacy.toString());
        ok(!old.item(1).has("dishMarkup")&&!old.item(1).has("dishStep")&&old.stock(1)==20, "Legacy dish changed on load");
        old.cook(1,"Stew",10,30000,3900,2300,7000,3,"Meat = 300","",false,47,1);
        ok(hasRate(open(disk),1,47,1)&&old.stock(1)==20, "Legacy dish could not save pricing");
        System.out.println(checks+" dish pricing, persistence, rollback and backup checks passed");
    }
}
