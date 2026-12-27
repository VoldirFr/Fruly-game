package fruly.game;

import java.io.IOException;
import java.util.Arrays;

public final class ProgressSaveTest {
    private static int checks;
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("progress check "+checks);
        checks++;
    }

    private static void rejects(byte[] bytes) {
        try {
            ProgressSave.decode(bytes);
            throw new AssertionError("invalid save accepted");
        } catch (IOException expected) { checks++; }
    }

    public static void main(String[] args) throws IOException {
        SkinInventory inventory=new SkinInventory();
        for (SkinCatalog.Id skin:SkinCatalog.Id.values()) {
            inventory.unlock(skin);
            inventory.select(skin);
            byte[] data=new ProgressSave("Früly",851,781,3,1,2,3,1,3,inventory).encode();
            ProgressSave loaded=ProgressSave.decode(data);
            check(loaded.name.equals("Früly") && loaded.steps==851 && loaded.coins==781);
            check(loaded.bucketLevel==3 && loaded.matchaLevel==1 && loaded.veganLevel==2 && loaded.sugarLevel==3);
            check(loaded.freezeLevel==1 && loaded.flightLevel==3);
            check(loaded.inventory.getSelectedSkin()==skin);
            check(loaded.inventory.getOwnedSkins().equals(inventory.getOwnedSkins()));
            rejects(Arrays.copyOf(data,data.length-1));
            rejects(Arrays.copyOf(data,data.length+1));
            data[3]++;
            rejects(data);
        }
        rejects(new ProgressSave("A",1,-1,0,0,2,3,inventory).encode());
        byte[] old=new ProgressSave("Test",1,500,0,1,2,3,inventory).encode();
        System.arraycopy(old,24,old,22,old.length-24);
        old=Arrays.copyOf(old,old.length-2);
        old[3]=4;
        ProgressSave fourth=ProgressSave.decode(old);
        check(fourth.freezeLevel==0 && fourth.flightLevel==0 && fourth.sugarLevel==3);
        System.arraycopy(old,22,old,21,old.length-22);
        old=Arrays.copyOf(old,old.length-1);
        old[3]=3;
        ProgressSave third=ProgressSave.decode(old);
        check(third.sugarLevel==0 && third.veganLevel==2);
        rejects(new ProgressSave("Test",1,500,0,1,2,5,inventory).encode());
        // A v2 save has no third level byte after the two lab purchases.
        System.arraycopy(old,21,old,20,old.length-21);
        old=Arrays.copyOf(old,old.length-1);
        old[3]=2;
        ProgressSave previous=ProgressSave.decode(old);
        check(previous.matchaLevel==1 && previous.veganLevel==0);
        old[3]=1;
        ProgressSave migrated=ProgressSave.decode(old);
        check(migrated.bucketLevel==0 && migrated.matchaLevel==0);
        rejects(new ProgressSave("Test",1,500,5,0,2,3,inventory).encode());
        rejects(new ProgressSave("Test",1,500,0,0,5,3,inventory).encode());
        ProgressSave max=ProgressSave.decode(new ProgressSave("Test",4000,1,4,4,4,4,4,4,inventory).encode());
        check(max.matchaLevel==4 && max.bucketLevel==4 && max.veganLevel==4 && max.sugarLevel==4 &&
              max.flightLevel==4 && max.freezeLevel==4);
        rejects(new byte[5000]);
        System.out.println("ProgressSaveTest: "+checks+" checks passed");
    }
}
