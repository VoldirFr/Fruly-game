package fruly.game;

import java.io.*;
import java.util.zip.*;
import java.nio.*;
import java.lang.reflect.Field;

// Export the actual interleaved SceneKit vertex streams (position, normal, RGBA).
public class Export {
    static void save(String name, Mesh mesh) throws Exception {
        Field field=Mesh.class.getDeclaredField("buffer");
        field.setAccessible(true);
        FloatBuffer source=((FloatBuffer)field.get(mesh)).duplicate();
        source.rewind();
        ByteBuffer data=ByteBuffer.allocate(source.remaining()*4).order(ByteOrder.LITTLE_ENDIAN);
        data.asFloatBuffer().put(source);
        if(data.capacity()%120!=0) throw new IOException(name);
        try(OutputStream out=new DeflaterOutputStream(new FileOutputStream("ios/Fruly.swiftpm/Models/"+name+".mesh"),new Deflater(9,true))) {
            out.write(data.array());
        }
    }

    public static void main(String[] args) throws Exception {
        save("room",Conservatory.room());
        save("roof",Conservatory.roof());
        save("plank",Conservatory.plank(4.87f,.12f,4f,1.35f,0));
        save("berry",new FruitBody(SkinCatalog.Id.STRAWBERRY).build());
        save("pink",new FruitBody(SkinCatalog.Id.YOGURT_STRAWBERRY).build());
        save("blue",new FruitBody(SkinCatalog.Id.YOGURT_BLUEBERRY).build());
        save("pin",KitchenHazards.pin(4.05f));
        save("toaster",KitchenHazards.toaster());
        save("coin",Mesh.coin(24));
        save("blade",KitchenHazards.knife());
        save("rack",KitchenHazards.rack());
        save("mixer",KitchenHazards.mixer());
        save("whisk",KitchenHazards.whisk());
        save("plates",KitchenHazards.plates());
        save("target",KitchenHazards.target());
        save("toast",KitchenHazards.toast());
        save("ice",KitchenHazards.badge(MatchaProduct.Kind.FREEZE));
        save("flight",KitchenHazards.badge(MatchaProduct.Kind.FLIGHT));
    }
}
