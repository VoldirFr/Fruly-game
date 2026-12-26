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
            byte[] data=new ProgressSave("Früly",851,781,3,1,inventory).encode();
            ProgressSave loaded=ProgressSave.decode(data);
            check(loaded.name.equals("Früly") && loaded.steps==851 && loaded.coins==781);
            check(loaded.bucketLevel==3 && loaded.matchaLevel==1);
            check(loaded.inventory.getSelectedSkin()==skin);
            check(loaded.inventory.getOwnedSkins().equals(inventory.getOwnedSkins()));
            rejects(Arrays.copyOf(data,data.length-1));
            rejects(Arrays.copyOf(data,data.length+1));
            data[3]++;
            rejects(data);
        }
        rejects(new ProgressSave("A",1,-1,0,0,inventory).encode());
        byte[] old=new ProgressSave("Test",1,500,0,1,inventory).encode();
        old[3]=1;
        ProgressSave migrated=ProgressSave.decode(old);
        check(migrated.bucketLevel==0 && migrated.matchaLevel==0);
        rejects(new ProgressSave("Test",1,500,4,0,inventory).encode());
        rejects(new byte[5000]);
        System.out.println("ProgressSaveTest: "+checks+" checks passed");
    }
}
