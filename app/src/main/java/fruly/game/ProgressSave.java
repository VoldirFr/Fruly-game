package fruly.game;

import java.io.*;
import java.util.LinkedHashSet;
import java.util.Set;

/** Versioned, data-only snapshot. Audio and other device preferences stay local. */
final class ProgressSave {
    private static final int MAGIC=0x46524C01;
    final String name;
    final int steps,coins;
    final boolean bucket,matcha;
    final SkinInventory inventory;

    ProgressSave(String name,int steps,int coins,boolean bucket,boolean matcha,SkinInventory skins) {
        this.name=name;
        this.steps=steps;
        this.coins=coins;
        this.bucket=bucket;
        this.matcha=matcha;
        inventory=new SkinInventory(skins.getOwnedStorageIds(),skins.getSelectedStorageId());
    }

    byte[] encode() throws IOException {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(DataOutputStream out=new DataOutputStream(bytes)) {
            out.writeInt(MAGIC);
            out.writeUTF(name);
            out.writeInt(steps);
            out.writeInt(coins);
            out.writeBoolean(bucket);
            out.writeBoolean(matcha);
            out.writeUTF(inventory.getSelectedStorageId());
            Set<String> owned=inventory.getOwnedStorageIds();
            out.writeInt(owned.size());
            for(String id:owned) out.writeUTF(id);
        }
        return bytes.toByteArray();
    }

    static ProgressSave decode(byte[] bytes) throws IOException {
        if(bytes==null || bytes.length>4096) throw new IOException("Invalid snapshot size");
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes))) {
            if(in.readInt()!=MAGIC) throw new IOException("Unknown snapshot format");
            String name=PlayerName.normalize(in.readUTF());
            int steps=in.readInt(), coins=in.readInt();
            int bucket=in.readUnsignedByte(), matcha=in.readUnsignedByte();
            String selected=in.readUTF();
            int count=in.readInt();
            if(name==null || steps<0 || coins<0 || bucket>1 || matcha>1 ||
                    count<1 || count>SkinCatalog.Id.values().length) throw new IOException("Invalid profile");
            Set<String> ids=new LinkedHashSet<>();
            for(int i=0;i<count;i++) {
                String id=in.readUTF();
                if(SkinCatalog.fromStorage(id)==null || !ids.add(id)) throw new IOException("Invalid skin");
            }
            if(in.available()!=0 || !ids.contains(selected) || !ids.contains(SkinCatalog.Id.STRAWBERRY.storageId))
                throw new IOException("Invalid inventory");
            return new ProgressSave(name,steps,coins,bucket==1,matcha==1,new SkinInventory(ids,selected));
        }
    }

    String summary() {
        return name+" • "+steps+" pas • "+coins+" pièces • "+inventory.getOwnedSkins().size()+" fruits";
    }
}
