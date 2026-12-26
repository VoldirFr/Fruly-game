package fruly.game;

import java.io.*;
import java.util.LinkedHashSet;
import java.util.Set;

/** Versioned, data-only snapshot. Audio and other device preferences stay local. */
final class ProgressSave {
    private static final int LEGACY=0x46524C01, V2=0x46524C02, V3=0x46524C03, V4=0x46524C04, MAGIC=0x46524C05;
    final String name;
    final int steps,coins;
    final int bucketLevel,matchaLevel,veganLevel,sugarLevel,freezeLevel,flightLevel;
    final SkinInventory inventory;

    ProgressSave(String name,int steps,int coins,int bucket,int matcha,int vegan,int sugar,SkinInventory skins) {
        this(name,steps,coins,bucket,matcha,vegan,sugar,0,0,skins);
    }

    ProgressSave(String name,int steps,int coins,int bucket,int matcha,int vegan,int sugar,
                 int freeze,int flight,SkinInventory skins) {
        freezeLevel=freeze;
        flightLevel=flight;
        this.name=name;
        this.steps=steps;
        this.coins=coins;
        bucketLevel=bucket;
        matchaLevel=matcha;
        veganLevel=vegan;
        sugarLevel=sugar;
        inventory=new SkinInventory(skins.getOwnedStorageIds(),skins.getSelectedStorageId());
    }

    byte[] encode() throws IOException {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(DataOutputStream out=new DataOutputStream(bytes)) {
            out.writeInt(MAGIC);
            out.writeUTF(name);
            out.writeInt(steps);
            out.writeInt(coins);
            out.writeByte(bucketLevel);
            out.writeByte(matchaLevel);
            out.writeByte(veganLevel);
            out.writeByte(sugarLevel);
            out.writeByte(freezeLevel);
            out.writeByte(flightLevel);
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
            int format=in.readInt();
            if(format!=MAGIC && format!=V4 && format!=V3 && format!=V2 && format!=LEGACY) throw new IOException("Unknown snapshot format");
            String name=PlayerName.normalize(in.readUTF());
            int steps=in.readInt(), coins=in.readInt();
            int bucket=in.readUnsignedByte(), matcha=in.readUnsignedByte();
            int vegan=(format>=V3) ? in.readUnsignedByte() : 0;
            int sugar=format>=V4 ? in.readUnsignedByte() : 0;
            int freeze=format==MAGIC ? in.readUnsignedByte() : 0;
            int flight=format==MAGIC ? in.readUnsignedByte() : 0;
            if(freeze>MatchaProduct.MAX_LEVEL || flight>MatchaProduct.MAX_LEVEL)
                throw new IOException("Invalid bonus level");
            if(format==LEGACY) {
                if(bucket>1 || matcha>1) throw new IOException("Invalid legacy level");
                bucket=matcha=0; // v29 resets pre-upgrade laboratory purchases.
            }
            String selected=in.readUTF();
            int count=in.readInt();
            if(sugar>MatchaProduct.MAX_LEVEL || vegan>MatchaProduct.MAX_LEVEL || name==null || steps<0 || coins<0 || bucket>MatchaProduct.MAX_LEVEL || matcha>MatchaProduct.MAX_LEVEL ||
                    count<1 || count>SkinCatalog.Id.values().length) throw new IOException("Invalid profile");
            Set<String> ids=new LinkedHashSet<>();
            for(int i=0;i<count;i++) {
                String id=in.readUTF();
                if(SkinCatalog.fromStorage(id)==null || !ids.add(id)) throw new IOException("Invalid skin");
            }
            if(in.available()!=0 || !ids.contains(selected) || !ids.contains(SkinCatalog.Id.STRAWBERRY.storageId))
                throw new IOException("Invalid inventory");
            return new ProgressSave(name,steps,coins,bucket,matcha,vegan,sugar,freeze,flight,new SkinInventory(ids,selected));
        }
    }

    String summary() {
        return name+" • "+steps+" pas • "+coins+" pièces • "+inventory.getOwnedSkins().size()+" fruits";
    }
}
