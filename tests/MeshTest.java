package fruly.game;

import java.lang.reflect.Field;
import java.nio.FloatBuffer;

public final class MeshTest {
    private static int checks;
    private static Field bufferField;
    private static Field countField;

    public static void main(String[] args) throws Exception {
        bufferField = Mesh.class.getDeclaredField("buffer");
        countField = Mesh.class.getDeclaredField("vertexCount");
        bufferField.setAccessible(true);
        countField.setAccessible(true);
        for (SkinCatalog.Id id : SkinCatalog.Id.values()) {
            validateMesh(id.name(), new FruitBody(id).build());
        }
        FruitBody berry = new FruitBody(SkinCatalog.Id.STRAWBERRY);
        float cut = berry.surface(0,0,1)[2];
        check(cut > 0 && berry.surface(0,0,-1)[2] < -2*cut, "rounded strawberry back");
        for (int i=-7;i<=7;i++) {
            check(Math.abs(berry.surface(i*.1f,0,1)[2]-cut)<.015f, "flat strawberry cut");
        }
        String[] names = {
                "cube", "rounded box", "capsule", "fork", "coin", "strawberry",
                "leaves", "kiwi", "dragon fruit", "water", "tsunami", "sphere",
                "glass", "cylinder", "takeaway cup", "disc"
        };
        Mesh[] meshes = {
                Mesh.cube(0xFFFFFF), Mesh.roundedBox(0xFFFFFF),
                Mesh.capsuleY(20, 14, 0xFFFFFF), Mesh.fork(new java.io.FileInputStream(args[0])),
                Mesh.coin(48), Mesh.strawberryBody(), Mesh.strawberryLeaves(),
                Mesh.kiwiSlice(), Mesh.dragonFruitChunk(), Mesh.water(), Mesh.tsunami(),
                Mesh.sphere(24, 16, 0xFFFFFF), Mesh.glass(),
                Mesh.cylinderY(40, 0.5f, 1f, 0xFFFFFF), Mesh.takeawayCup(),
                Mesh.disc(48, 0xFFFFFF)
        };
        for (int index = 0; index < meshes.length; index++) {
            validateMesh(names[index], meshes[index]);
        }
        validateMesh("flood tile",Mesh.floodTile());
        testCupPrint();
        testPour();
        validateMesh("fruit bucket",Mesh.fruitBucket());
        validateMesh("stacked pail",Mesh.fruitBucket(false));
        testConservatory();
        validateMesh("retro toaster",KitchenHazards.toaster());
        validateMesh("buttered toast",KitchenHazards.toast());
        validateMesh("tap",KitchenHazards.tap(KitchenHazards.STATION));
        validateMesh("short tap",KitchenHazards.tap(KitchenHazards.STATION-1.35f));
        validateMesh("rolling pin",KitchenHazards.pin(4.05f));
        validateMesh("rack",KitchenHazards.rack());
        validateMesh("knife",KitchenHazards.knife());
        validateMesh("mixer",KitchenHazards.mixer());
        validateMesh("whisk",KitchenHazards.whisk());
        validateMesh("plates",KitchenHazards.plates());
        validateMesh("ice",KitchenHazards.badge(MatchaProduct.Kind.FREEZE));
        validateMesh("flight",KitchenHazards.badge(MatchaProduct.Kind.FLIGHT));
        validateMesh("warning stripes",KitchenHazards.target());
        validateMesh("sink",Kitchen.sink());
        validateMesh("cooktop",Kitchen.stove());
        validateMesh("cutting board",Kitchen.vegetables());
        validateMesh("no sugar label",Mesh.noSugarLabel());
        validateMesh("vegan label",Mesh.veganLabel());
        validateMesh("magnet fruit",Mesh.smallFruit(0xE45534));
        validateMesh("crouton",Mesh.crouton(7));
        validateMesh("crouton side",Mesh.crouton(31));
        validateMesh("salt",Mesh.shaker(false));
        validateMesh("pepper",Mesh.shaker(true));
        testArmContinuity();
        testOutwardNormals();
        testCoinShape();
        testCapsulePoles();
        testRoundedBoxPoles();
        testStrawberryNormals();
        System.out.println("MeshTest: " + checks + " checks passed");
    }

    private static void validateMesh(String name, Mesh mesh) throws Exception {
        FloatBuffer buffer = buffer(mesh);
        int count = count(mesh);
        check(count > 0 && count % 3 == 0, name + " has complete triangles");
        boolean finite = true;
        boolean unitNormals = true;
        for (int vertex = 0; vertex < count; vertex++) {
            int offset = vertex * 10;
            for (int component = 0; component < 10; component++) {
                float value = buffer.get(offset + component);
                finite &= !Float.isNaN(value) && !Float.isInfinite(value);
            }
            float x = buffer.get(offset + 3);
            float y = buffer.get(offset + 4);
            float z = buffer.get(offset + 5);
            float length = (float) Math.sqrt(x * x + y * y + z * z);
            unitNormals &= Math.abs(length - 1f) <= 0.02f;
        }
        check(finite, name + " has only finite vertex values");
        check(unitNormals, name + " has unit normals");
    }

    private static void testConservatory() throws Exception {
        Mesh room=Conservatory.room(),roof=Conservatory.roof(),pantry=Conservatory.pantry();
        validateMesh("cabinetry",room);
        validateMesh("glasshouse",roof);
        validateMesh("orchard",Conservatory.orchard());
        validateMesh("windmill",Conservatory.sails());
        validateMesh("pantry",pantry);
        for(Mesh mesh:new Mesh[]{roof,pantry}) {
            FloatBuffer vertices=buffer(mesh);
            boolean clear=true;
            for(int i=0;i<count(mesh);i++) {
                float x=Math.abs(vertices.get(i*10)),y=vertices.get(i*10+1),z=vertices.get(i*10+2);
                if(z>-9 && z<10 && x<4.8f && y<5) clear=false;
            }
            check(clear,"overhead and side details clear the intro path");
        }
        for(int index=0;index<4;index++) {
            Mesh plank=Conservatory.plank(4.87f,.12f,4f,1.35f,index);
            validateMesh("plank",plank);
            FloatBuffer v=buffer(plank);
            float min=10,max=-10;
            boolean flat=true;
            for(int j=0;j<count(plank);j++) {
                float x=v.get(j*10),y=v.get(j*10+1),z=v.get(j*10+2);
                min=Math.min(min,z);
                max=Math.max(max,z);
                if(Math.abs(x)<2.31f && y>=0) flat=false;
            }
            check(min==-2f && max==2f,"boards join at the exact repeat distance");
            check(flat,"inlays stay below feet and water");
        }
    }

    private static void testPour() throws Exception {
        GlassPour pour = new GlassPour();
        GlassPour.Flow flow = new GlassPour.Flow(pour);
        GlassPour.Jet jet=new GlassPour.Jet();
        int flowing=0;
        for(int tick=110;tick<=225;tick++) {
            float t=tick*.01f;
            pour.pose(TipMotion.angle(t));
            check(Math.abs(pour.z-GlassPour.SCALE*.27f*pour.cos-
                    (GlassPour.Z-GlassPour.SCALE*.27f))<.0001f,"pivot stays planted");
            Mesh stream=jet.update(flow,pour,t);
            if(stream!=null) {
                flowing++;
                validateMesh("pouring sheet",stream);
                FloatBuffer data=buffer(stream);
                boolean onTrack=true;
                for(int i=0;i<count(stream);i++) {
                    onTrack &= Math.abs(data.get(i*10))<2.31f && data.get(i*10+1)>0 &&
                            data.get(i*10+2)>1.7f && data.get(i*10+2)<GlassPour.Z;
                }
                check(onTrack,"water stream on the centre lane behind the fruit");
            }
            if(jet.impact>0) check(jet.landingZ>=2.2f && jet.landingZ<3.6f,"splash on board");
        }
        check(flowing>55,"sustained pour");
        pour.pose(TipMotion.REST);
        check(Math.abs(pour.y+GlassPour.SCALE*(.85f*pour.cos-.35f*pour.sin)-.018f)<.001f,
                "outer lip settles on table");
        float previous=0;
        for(int i=100;i<=230;i++) {
            float landed=flow.landed(i*.01f);
            check(landed>=previous && landed<=1,"arrival conserves volume");
            previous=landed;
        }
        check(previous>.9999f && flow.landed(1.40f)==0,"all parcels reach the board after falling");
        pour.pose(0);
        float initial=pour.volume(pour.level), last=1;
        for(int angle=0;angle<=105;angle++) {
            pour.pose(angle);
            check(pour.remaining<=last+.0001f,"no refill during tipping");
            last=pour.remaining;
            check(Math.abs(pour.volume(pour.level)/initial-last)<.001f,"volume matches fill mesh");
            check(pour.lipY>0, "rim stays above table");
            Mesh liquid=pour.liquid();
            if(angle>=85) {
                check(liquid==null,"tumbler drains");
                continue;
            }
            validateMesh("liquid",liquid);
            FloatBuffer v=buffer(liquid);
            boolean level=true;
            for(int i=0;i<count(liquid);i++) {
                float h=pour.sin*v.get(i*10)+pour.cos*v.get(i*10+1);
                level &= h<=pour.level+.0001f;
                if(i%12>=6 && i%12<9) level &= Math.abs(h-pour.level)<.0001f;
            }
            check(level,"horizontal free surface");
            if(pour.remaining<1f) {
                check(Math.abs(pour.y+GlassPour.SCALE*pour.level-pour.lipY)<.001f,"water touches lip");
                check(pour.lipZ-pour.drift()>2.19f && pour.lipZ-pour.drift()<GlassPour.Z,"jet hits table");
            }
        }
    }

    private static void testCupPrint() throws Exception {
        Mesh cup = Mesh.takeawayCup();
        FloatBuffer data = buffer(cup);
        int green = 0;
        for (int i=0;i<count(cup)*10;i+=10) {
            if (Math.round(255*data.get(i+6)) != 0x2E) continue;
            float x=data.get(i), y=data.get(i+1), z=data.get(i+2);
            float radius=.27f+(y-.035f)*.07f/.685f;
            check(z>0 && Math.abs(Math.hypot(x,z)-radius)<.00001, "green ink on front wall");
            green++;
        }
        check(green>0, "cup has a printed circle");
    }

    private static void testArmContinuity() throws Exception {
        ArmMesh arm = new ArmMesh();
        Mesh first = arm.pose(.5f,.83f,0,.7f,.65f,-.1f,.77f,.8f,.42f);
        for (int side : new int[]{-1,1}) {
            for (int frame=0;frame<=20;frame++) {
                float t=frame/20f;
                Mesh pose=arm.pose(side*.5f,.83f,0,side*.7f,.65f+.6f*t,-.1f,
                        side*(.77f-.11f*t),.8f+.83f*t,.42f-.8f*t);
                validateMesh("arm",pose);
                check(first==pose, "arm reuses mesh storage");
                FloatBuffer data=buffer(pose);
                boolean closed=true;
                for(int r=1;r<ArmMesh.STEPS;r++) {
                    for(int j=0;j<ArmMesh.SIDES;j++) {
                        int start=(r*ArmMesh.SIDES+j)*60;
                        int previous=start-ArmMesh.SIDES*60+20;
                        for(int k=0;k<6;k++) closed &= data.get(start+k)==data.get(previous+k);
                    }
                }
                check(closed,"continuous arm positions and normals");
            }
        }
    }

    private static void testOutwardNormals() throws Exception {
        check(outwardDot(Mesh.roundedBox(0xFFFFFF), 0f) > 0d,
                "rounded box normals point outward");
        check(outwardDot(Mesh.sphere(24, 16, 0xFFFFFF), 0f) > 0d,
                "sphere normals point outward");
        check(outwardDot(Mesh.capsuleY(20, 14, 0xFFFFFF), 0f) > 0d,
                "capsule normals point outward");
        check(outwardDot(Mesh.dragonFruitChunk(), 0f) > 0d,
                "dragon fruit normals point outward");
    }

    private static void testCoinShape() throws Exception {
        Mesh mesh = Mesh.coin(48);
        FloatBuffer buffer = buffer(mesh);
        int count = count(mesh);
        float maximumRadius = 0f;
        for (int vertex = 0; vertex < count; vertex++) {
            int offset = vertex * 10;
            float x = buffer.get(offset);
            float y = buffer.get(offset + 1);
            maximumRadius = Math.max(maximumRadius, (float) Math.sqrt(x * x + y * y));
        }
        check(maximumRadius > 0.33f && maximumRadius < 0.341f,
                "coin keeps a circular silhouette");
        check(count >= 1000, "coin uses a smooth bevel");
    }

    private static void testCapsulePoles() throws Exception {
        Mesh mesh = Mesh.capsuleY(20, 14, 0xFFFFFF);
        FloatBuffer buffer = buffer(mesh);
        int count = count(mesh);
        boolean bottom = false;
        boolean top = false;
        boolean valid = true;
        for (int vertex = 0; vertex < count; vertex++) {
            int offset = vertex * 10;
            float y = buffer.get(offset + 1);
            if (Math.abs(Math.abs(y) - 0.5f) > 0.0001f) {
                continue;
            }
            float nx = buffer.get(offset + 3);
            float ny = buffer.get(offset + 4);
            float nz = buffer.get(offset + 5);
            bottom |= y < 0f;
            top |= y > 0f;
            valid &= Math.abs(nx) < 0.0001f && Math.abs(nz) < 0.0001f
                    && Math.abs(ny - Math.signum(y)) < 0.0001f;
        }
        check(bottom && top && valid, "capsule poles have clean axial normals");
    }

    private static void testRoundedBoxPoles() throws Exception {
        Mesh mesh = Mesh.roundedBox(0xFFFFFF);
        FloatBuffer buffer = buffer(mesh);
        int count = count(mesh);
        boolean valid = true;
        for (int vertex = 0; vertex < count; vertex++) {
            int offset = vertex * 10;
            float y = buffer.get(offset + 1);
            if (Math.abs(Math.abs(y) - 0.5f) > 0.0001f) {
                continue;
            }
            valid &= Math.abs(buffer.get(offset + 4) - Math.signum(y)) < 0.0001f;
        }
        check(valid, "rounded box poles are closed and axial");
    }

    private static void testStrawberryNormals() throws Exception {
        Mesh mesh = Mesh.strawberryBody();
        FloatBuffer buffer = buffer(mesh);
        int count = count(mesh);
        float minimumRadial = 1f;
        float maximumRadial = 0f;
        for (int vertex = 0; vertex < count; vertex++) {
            int offset = vertex * 10;
            float nx = buffer.get(offset + 3);
            float nz = buffer.get(offset + 5);
            float radial = (float) Math.sqrt(nx * nx + nz * nz);
            minimumRadial = Math.min(minimumRadial, radial);
            maximumRadial = Math.max(maximumRadial, radial);
        }
        check(outwardDot(mesh, 0.6f) > 0d, "strawberry normals point outward");
        check(minimumRadial < 0.1f && maximumRadial > 0.8f,
                "strawberry normals vary smoothly from poles to sides");
        check(count >= 5000, "strawberry keeps a high-density smooth surface");
    }

    private static double outwardDot(Mesh mesh, float centerY) throws Exception {
        FloatBuffer buffer = buffer(mesh);
        int count = count(mesh);
        double result = 0d;
        for (int vertex = 0; vertex < count; vertex++) {
            int offset = vertex * 10;
            result += buffer.get(offset) * buffer.get(offset + 3)
                    + (buffer.get(offset + 1) - centerY) * buffer.get(offset + 4)
                    + buffer.get(offset + 2) * buffer.get(offset + 5);
        }
        return result / count;
    }

    private static FloatBuffer buffer(Mesh mesh) throws Exception {
        return (FloatBuffer) bufferField.get(mesh);
    }

    private static int count(Mesh mesh) throws Exception {
        return countField.getInt(mesh);
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
