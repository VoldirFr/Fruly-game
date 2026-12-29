package fruly.game;

import fruly.game.MatchaProduct.Kind;

import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

final class RunnerRenderer implements GLSurfaceView.Renderer {
    interface EventListener {
        void onCoinsCollected(int count);
        void onGameOver();

        void onStateChanged();
    }

    private static final String VERTEX_SHADER = FruitShader.VERTEX +
            "uniform mediump float uFruit;\n" +
            "uniform vec3 uFlood;\n" +
            "uniform mat4 uModel;\n" +
            "uniform mat4 uViewProjection;\n" +
            "uniform mat4 uView;\n" +
            "attribute vec4 aPosition;\n" +
            "attribute vec3 aNormal;\n" +
            "attribute vec4 aColor;\n" +
            "varying vec4 vColor;\n" +
            "varying float vLight;\n" +
            "varying mediump float vTrackZ;\n" +
            "varying float vDepth;\n" +
            "varying float vSpecular;\n" +
            "varying float vRim;\n" +
            "void main() {\n" +
            "  vec4 world = uModel * aPosition;\n" +
            "  if(uFlood.x>0.) {\n" +
            "    float d=world.z-uFlood.y;\n" +
            "    float ripple=.052*sin(world.z*2.9+uFlood.z+world.x*2.6)+.025*sin(world.x*5.-uFlood.z+world.z*1.6);\n" +
            "    float lip=smoothstep(0.,.85,d);\n" +
            "    world.y=mix(.018,max(.012,world.y+uFlood.x*ripple),lip);\n" +
            "  }\n" +
            "  vTrackZ = world.z;\n" +
            "  gl_Position = uViewProjection * world;\n" +
            "  vec4 viewPosition = uView * world;\n" +
            "  vDepth = max(0.0, -viewPosition.z);\n" +
            "  mat3 normalMatrix = mat3(uModel[0].xyz, uModel[1].xyz, uModel[2].xyz);\n" +
            "  vec3 normal = normalize(normalMatrix * aNormal);\n" +
            "  mat3 viewNormalMatrix = mat3(uView[0].xyz, uView[1].xyz, uView[2].xyz);\n" +
            "  vec3 viewNormal = normalize(viewNormalMatrix * normal);\n" +
            "  vec3 viewDirection = normalize(-viewPosition.xyz);\n" +
            "  vec3 lightDirection = normalize(vec3(0.35, 0.85, 0.45));\n" +
            "  float diffuse = max(dot(normal, lightDirection), 0.0);\n" +
            "  vec3 reflected = reflect(-lightDirection, normal);\n" +
            "  vSpecular = pow(max(dot(reflected, viewDirection), 0.0), 24.0);\n" +
            "  vRim = pow(1.0 - max(dot(viewNormal, viewDirection), 0.0), 2.0);\n" +
            "  vLight = 0.60 + 0.40 * diffuse;\n" +
            "  vLocal=aPosition.xyz; vNormal=normal; vFacing=dot(viewNormal,viewDirection);\n" +
            "  if(uFruit < -3.5 && uFruit > -4.5) vLocal=viewPosition.xyz*viewNormalMatrix;\n" +
            "  vColor = aColor;\n" +
            "  if(uFlood.x>0.) {\n" +
            "    float wash=.5+.3*sin(world.x*3.+world.z*1.6+uFlood.z)+.2*cos(world.z*3.1-world.x);\n" +
            "    vColor.rgb=mix(vec3(.08,.58,.75),vec3(.44,.9,.85),wash);\n" +
            "  }\n" +
            "}\n";

    private static final String FRAGMENT_SHADER =
            "precision mediump float;\n" + FruitShader.FRAGMENT + CupPrint.GLSL +
            "uniform float uTime, uEdge;\n" +
            "uniform float uWaterCut, uIce;\n" +
            "uniform float uAlpha;\n" +
            "varying vec4 vColor;\n" +
            "varying float vLight;\n" +
            "varying mediump float vTrackZ;\n" +
            "varying float vDepth;\n" +
            "varying float vSpecular;\n" +
            "varying float vRim;\n" +
            "void main() {\n" +
            "  if (vTrackZ >= uWaterCut) discard;\n" +
            "  if(uIce > .5) {\n" +
            "    float value = dot(vColor.rgb,vec3(.30,.54,.16));\n" +
            "    vec3 frost = mix(vec3(.03,.20,.63),vec3(.48,.97,1.),clamp(value*1.35+.18,0.,1.));\n" +
            "    float glint = smoothstep(.91,1.,sin(15.*vLocal.y+10.*vLocal.x-5.*uTime));\n" +
            "    gl_FragColor=vec4(frost*vLight+vec3(.13,.25,.27)*(glint+1.6*vRim+vSpecular),uAlpha); return;\n" +
            "  }\n" +
            "  if(uFruit < -6.5) {\n" +
            "    float d=max(0.,vTrackZ-uEdge);\n" +
            "    float x=vLocal.x;\n" +
            "    float curl=.06*sin(3.2*x+uTime*4.)+.037*sin(x*6.-3.*uTime);\n" +
            "    float lip=d-.10-curl;\n" +
            "    float light=sin(x*3.+d*4.+uTime*3.)+.55*cos(x*5.-d*3.+uTime*2.);\n" +
            "    float glint=smoothstep(1.28,1.52,light);\n" +
            "    vec3 c=mix(vec3(.015,.51,.79),vec3(.18,.86,.86),.56+.25*light);\n" +
            "    float froth=1.-smoothstep(.0,.105,abs(lip));\n" +
            "    froth+=.66*(1.-smoothstep(.01,.048,abs(lip-.22-.06*light)))*smoothstep(-.4,.48,light);\n" +
            "    c=mix(c,vec3(.86,1.,1.),min(1.,froth+.5*glint));\n" +
            "    gl_FragColor=vec4(c,uAlpha*smoothstep(-.1,.005,lip));return;\n" +
            "  }\n" +
            "  if(uFruit < -4.5) {\n" +
            "    float edge=pow(1.-clamp(abs(vFacing),0.,1.),2.);\n" +
            "    float shine=smoothstep(.957,.995,abs(sin(vNormal.x*5.+vNormal.z*2.)));\n" +
            "    if(uFruit < -5.5) {\n" +
            "      float rim=step(.845,vLocal.y)+1.-smoothstep(.0,.019,vLocal.y);\n" +
            "      gl_FragColor=vec4(.74,.95,1.,uAlpha*(.032+.21*edge+.092*shine+.41*rim));return;\n" +
            "    }\n" +
            "    float wave=.5+.5*sin(vLocal.y*15.+uTime*4.+vLocal.z*6.);\n" +
            "    vec3 c=mix(vec3(.015,.46,.76),vec3(.15,.83,.94),.34+.23*wave+.39*vNormal.y);\n" +
            "    c=mix(c,vec3(.82,1.,1.),min(1.,edge*.6+shine*.31+step(.98,vNormal.y)*.45));\n" +
            "    gl_FragColor=vec4(c,uAlpha*(.64+.32*edge));return;\n" +
            "  }\n" +
            "  if(uFruit < -3.5) {\n" +
            "    float t=smoothstep(-.06,.55,normalize(vLocal).y);\n" +
            "    gl_FragColor=vec4(mix(vec3(1.,.927,.745),vec3(.306,.74,.925),t),1.); return;\n" +
            "  }\n" +
            "  if(uFruit < -2.5) { gl_FragColor=vec4(vColor.rgb*(.75+.29*vLight),1.); return; }\n" +
            "  if(uFruit < -2.1) {\n" +
            "    vec3 fill=mix(vec3(.71,.74,.80),vec3(1.05,1.,.95),smoothstep(.59,.99,vLight));\n" +
            "    vec3 c=vColor.rgb*fill+vec3(.06,.046,.017)*vRim;\n" +
            "    if(vLocal.y>5.3 && vColor.r>.96 && vColor.g>.84) c=vColor.rgb*1.14;\n" +
            "    gl_FragColor=vec4(mix(c,vec3(.91,.91,.76),.35*smoothstep(18.,65.,vDepth)),1.); return;\n" +
            "  }\n" +
            "  float fog = smoothstep(45.0, 120.0, vDepth);\n" +
            "  vec3 lit = (uFruit < -1.5 ? bucketInk(vColor.rgb,vLocal) : uFruit < -0.5 ? cupInk(vColor.rgb,vLocal) : vColor.rgb) * (vLight + vSpecular * 0.16);\n" +
            "  lit += vec3(vSpecular * 0.035 + vRim * 0.025);\n" +
            "  vec3 fogColor = vec3(0.58, 0.76, 0.65);\n" +
            "  if(uFruit>0.5) lit=paint(vColor.rgb);\n" +
                "  gl_FragColor = vec4(mix(lit, fogColor, fog * 0.45), vColor.a * uAlpha);\n" +
            "}\n";

    private static final float FORK_CROSS_ANGLE = 42f;
    private static final float FORK_ROOT_Y = 1.96718f;
    private static final float FORK_SCALE = .584203f;
    private static final float FORK_Z_OFFSET = .145f;


    private final RunnerGame game;
    private final EventListener eventListener;
    private SkinCatalog.Id playerSkin;
    private final float[] projection = new float[16];
    private final float[] view = new float[16];
    private final float[] viewProjection = new float[16];
    private final float[] model = new float[16];
    private final float[] local = new float[16];
    private final float[] playerRoot = new float[16];

    private volatile boolean hostPaused;
    private long lastFrameNanos;
    private float elapsed;
    private int program;
    private int positionHandle;
    private int normalHandle;
    private int colorHandle;
    private int modelHandle;
    private int viewHandle;
    private int viewProjectionHandle;
    private int floodHandle;
    private int waterCutHandle;
    private int alphaHandle;

    private final Mesh[] planks=new Mesh[4];
    private Mesh saltBody;
    private Mesh saltCap;
    private Mesh pepperBody;
    private Mesh pepperCap;
    private Mesh shakerHole;
    private final Mesh forkMesh;
    private Mesh coin;
    private Mesh greenCoin;
    private Mesh matchaCup, fruitBucket, veganLabel, sugarLabel;
    private Mesh[] miniFruits;
    private int materialHandle,iceHandle;
    private Mesh soot,rack,knife,mixer,whisk,plates,iceShard,freezeLabel,flightLabel;
    private boolean projecting;
    private final float[] shotMatrix=new float[16], shotModel=new float[16];
    private Mesh matchaBubble;
    private Mesh matchaSmoke;
    private Mesh particleGold;
    private Mesh particleRed;
    private Mesh particlePink;
    private FruitRenderer fruitRenderer;
    private Mesh playerShadow;
    private Mesh sky, room, roof, orchard, sails, pantry;
    private Mesh sink, hob, board, stackedBucket;
    private final IntroCamera introCamera = new IntroCamera();
    private Mesh water, floodTile;
    private Mesh incomingWave;
    private Mesh incomingMatchaWave;
    private Mesh waterFoam;
    private Mesh matchaFoam;
    private Mesh glass;
    private Mesh orange, dropMesh;
    private int timeHandle,edgeHandle;
    private Mesh toaster,toast,tapLong,tapShort,jetColumn,rollingPin,hazardTarget;
    private Mesh[] croutons;
    private static final float BOARD_WIDTH = RunnerGame.TRACK_WIDTH+.82f;

    private final android.content.res.Resources resources;

    RunnerRenderer(RunnerGame game, EventListener eventListener, SkinCatalog.Id playerSkin, android.content.res.Resources resources) {
        this.resources=resources;
        forkMesh = Mesh.fork(resources.openRawResource(R.raw.fourchette));
        this.game = game;
        this.eventListener = eventListener;
        this.playerSkin = playerSkin == null ? SkinCatalog.Id.STRAWBERRY : playerSkin;
    }

    void setPlayerSkin(SkinCatalog.Id selected) {
        if (playerSkin == selected) return;
        playerSkin = selected;
        fruitRenderer = new FruitRenderer(selected, materialHandle);
    }

    void setHostPaused(boolean hostPaused) {
        this.hostPaused = hostPaused;
        lastFrameNanos = 0L;
    }

    @Override
    public void onSurfaceCreated(GL10 unused, EGLConfig config) {
        GLES20.glClearColor(0.537f, 0.855f, 0.937f, 1f);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
        GLES20.glDisable(GLES20.GL_CULL_FACE);
        program = createProgram(VERTEX_SHADER, FRAGMENT_SHADER);
        positionHandle = GLES20.glGetAttribLocation(program, "aPosition");
        normalHandle = GLES20.glGetAttribLocation(program, "aNormal");
        colorHandle = GLES20.glGetAttribLocation(program, "aColor");
        modelHandle = GLES20.glGetUniformLocation(program, "uModel");
        viewHandle = GLES20.glGetUniformLocation(program, "uView");
        viewProjectionHandle = GLES20.glGetUniformLocation(program, "uViewProjection");
        floodHandle = GLES20.glGetUniformLocation(program, "uFlood");
        waterCutHandle = GLES20.glGetUniformLocation(program, "uWaterCut");
        alphaHandle = GLES20.glGetUniformLocation(program, "uAlpha");

        for(int i=0;i<planks.length;i++)
            planks[i]=Conservatory.plank(BOARD_WIDTH,RAIL_WIDTH,RunnerGame.PLANK_LENGTH,RunnerGame.LANE_WIDTH,i);
        saltBody = Mesh.shaker(false);
        saltCap = Mesh.cylinderY(40, 0.5f, 1f, 0x367557);
        pepperBody = Mesh.shaker(true);
        pepperCap = Mesh.cylinderY(40, 0.5f, 1f, 0x286E58);
        shakerHole = Mesh.sphere(12, 8, 0x4A4A46);
        coin = Mesh.coin(48);
        greenCoin = Mesh.coin(48, true);
        matchaCup = Mesh.takeawayCup();
        BucketLabel.load(resources);
        fruitBucket = Mesh.fruitBucket();
        veganLabel = Mesh.veganLabel();
        sugarLabel = Mesh.noSugarLabel();
        miniFruits = new Mesh[]{Mesh.smallFruit(0xF34845),Mesh.smallFruit(0xFFAF19),
                Mesh.smallFruit(0xE44A98),Mesh.smallFruit(0x94CE36)};
        materialHandle = GLES20.glGetUniformLocation(program, "uFruit");
        matchaSmoke = Mesh.sphere(10, 7, RunnerGame.MATCHA_SMOKE);
        matchaBubble = Mesh.sphere(16, 12, RunnerGame.MATCHA_GREEN);
        particleGold = Mesh.sphere(12, 8, 0xFFD95A);
        particleRed = Mesh.sphere(12, 8, 0xE85A68);
        particlePink = Mesh.sphere(12, 8, 0xF3A0A8);
        fruitRenderer = new FruitRenderer(playerSkin, materialHandle);
        playerShadow = Mesh.sphere(20, 12, 0x203B3A);
        iceHandle=GLES20.glGetUniformLocation(program,"uIce");
        iceShard=Mesh.sphere(5,3,0x7CE4FF);
        freezeLabel=KitchenHazards.badge(Kind.FREEZE);
        flightLabel=KitchenHazards.badge(Kind.FLIGHT);
        soot=Mesh.sphere(8,5,0x211F26);
        rack=KitchenHazards.rack();
        knife=KitchenHazards.knife();
        mixer=KitchenHazards.mixer();
        whisk=KitchenHazards.whisk();
        plates=KitchenHazards.plates();
        toaster=KitchenHazards.toaster();
        toast=KitchenHazards.toast();
        tapLong=KitchenHazards.tap(KitchenHazards.STATION);
        tapShort=KitchenHazards.tap(KitchenHazards.STATION-RunnerGame.LANE_WIDTH);
        jetColumn=Mesh.roundedCylinderY(20,.5f,1,0,0x43DFF1);
        rollingPin=KitchenHazards.pin(RunnerGame.TRACK_WIDTH);
        hazardTarget=KitchenHazards.target();
        sink = Kitchen.sink();
        hob = Kitchen.stove();
        board = Kitchen.vegetables();
        stackedBucket = Mesh.fruitBucket(false);
        sky=Mesh.cube(0xFFFFFF);
        room=Conservatory.room();
        roof=Conservatory.roof();
        orchard=Conservatory.orchard();
        sails=Conservatory.sails();
        pantry=Conservatory.pantry();
        water = Mesh.water();
        floodTile = Mesh.floodTile();
        incomingWave = Mesh.tsunami();
        incomingMatchaWave = Mesh.tsunami(true);
        waterFoam = Mesh.sphere(12, 8, 0xE7F7FF);
        matchaFoam = Mesh.sphere(12, 8, 0xC9F7D4);
        glass = Mesh.glass();
        Mesh.Batch citrus=new Mesh.Batch();
        citrus.oval(0,0,0,1.4f,1.33f,1.41f,0xFF8814);
        citrus.disc(0,.61f,0,.063f,.19f,0x7C4D24);
        citrus.oval(.26f,.75f,0,.61f,.15f,.31f,0x66BF33);
        orange=citrus.build();
        timeHandle=GLES20.glGetUniformLocation(program,"uTime");
        edgeHandle=GLES20.glGetUniformLocation(program,"uEdge");
        dropMesh = Mesh.sphere(12,8,0x54CDEB);
        croutons = new Mesh[]{Mesh.crouton(7),Mesh.crouton(31)};
        lastFrameNanos = 0L;
    }

    @Override
    public void onSurfaceChanged(GL10 unused, int width, int height) {
        GLES20.glViewport(0, 0, width, height);
        float aspect = height == 0 ? 1f : width / (float) height;
        Matrix.perspectiveM(projection, 0, 75f, aspect, 0.1f, 140f);
    }

    @Override
    public void onDrawFrame(GL10 unused) {
        float delta = frameDelta();
        if (!hostPaused && game.getState() != RunnerGame.State.PAUSED) {
            elapsed += delta;
            RunnerGame.State previousState = game.getState();
            int previousCoins = game.getCoinCount();
            if (previousState == RunnerGame.State.INTRO) {
                game.updateIntro(delta);
            } else if (previousState == RunnerGame.State.RUNNING) {
                game.update(delta);
            } else {
                game.updateIdle(delta);
            }
            int collected = game.getCoinCount() - previousCoins;
            if (collected > 0) {
                eventListener.onCoinsCollected(collected);
            }
            if (previousState != RunnerGame.State.GAME_OVER
                    && game.getState() == RunnerGame.State.GAME_OVER) {
                eventListener.onGameOver();
            }
            if (previousState != game.getState()) {
                eventListener.onStateChanged();
            }
        }

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        if (program == 0) {
            return;
        }
        GLES20.glUseProgram(program);
        GLES20.glUniform1f(timeHandle,elapsed);
        updateCamera();
        setViewUniforms(view, viewProjection);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glDepthMask(true);
        GLES20.glUniform1f(waterCutHandle, 1024f);
        drawKitchen();
        // Allow the endless track to extend beyond the far window.
        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT);
        drawTable();
        // Clip only obstacle geometry and its shadows at the trailing waterline.
        // A long shaker can still extend into the playable part of the track.
        if (game.getState()!=RunnerGame.State.READY && game.getState()!=RunnerGame.State.INTRO)
            GLES20.glUniform1f(waterCutHandle, game.getWaterZ());
        drawContactShadows();
        drawObstacles();
        boolean flooding = game.getState() == RunnerGame.State.GAME_OVER;
        if (!flooding) GLES20.glUniform1f(waterCutHandle, 1024f);
        drawMatchaPickups();
        drawCoins();
        if (flooding) {
            drawIncomingWaves();
            GLES20.glUniform1f(waterCutHandle, 1024f);
        }
        drawShots();
        drawPlayer();
        if (!flooding) drawIncomingWaves();
        drawWater();
        drawGlass();
        drawParticles();
    }

    private float frameDelta() {
        long now = System.nanoTime();
        float delta = 0f;
        if (lastFrameNanos != 0L && now > lastFrameNanos) {
            delta = Math.min(0.05f, (now - lastFrameNanos) / 1_000_000_000f);
        }
        lastFrameNanos = now;
        return delta;
    }

    private void updateCamera() {
        if (game.getState() == RunnerGame.State.INTRO) {
            updateIntroCamera();
            return;
        }
        float follow = game.getState()==RunnerGame.State.GAME_OVER
                ? CharacterAnimation.smoothStep((game.lossTime()-.5f)/(RunnerGame.FLOAT_SECONDS-.5f)) : 0f;
        float cameraX = game.getPlayerX() * .32f * (1f-follow);
        Matrix.setLookAtM(
                view,
                0,
                cameraX,
                RunnerGame.CAMERA_Y+3.45f*game.flightBlend(),
                RunnerGame.CAMERA_Z - 3f*follow - 2f*game.flightBlend(),
                cameraX * 0.70f,
                RunnerGame.CAMERA_LOOK_Y+6.6f*game.flightBlend(),
                RunnerGame.CAMERA_LOOK_Z,
                0f,
                1f,
                0f
        );
        Matrix.multiplyMM(viewProjection, 0, projection, 0, view, 0);
    }

    private void updateIntroCamera() {
        introCamera.update(game.getIntroTime(),game.getPlayerX());
        Matrix.setLookAtM(view,0,introCamera.x,introCamera.y,introCamera.z,
                introCamera.lookX,introCamera.lookY,introCamera.lookZ,0f,1f,0f);
        Matrix.multiplyMM(viewProjection, 0, projection, 0, view, 0);
    }

    private void setViewUniforms(float[] viewMatrix, float[] projectionMatrix) {
        GLES20.glUniformMatrix4fv(viewHandle, 1, false, viewMatrix, 0);
        GLES20.glUniformMatrix4fv(viewProjectionHandle, 1, false, projectionMatrix, 0);
    }

    private void drawKitchen() {
        // Use the runner's view for continuous parallax from the intro to the loss.
        GLES20.glUniform1f(materialHandle,-4f);
        drawCube(sky,0,0,-18,134,92,125,0);
        Matrix.setIdentityM(model,0);
        GLES20.glUniform1f(materialHandle,-3f);
        drawMesh(orchard,model);
        Matrix.translateM(model,0,Conservatory.MILL_X,Conservatory.MILL_Y,Conservatory.MILL_Z);
        Matrix.rotateM(model,0,elapsed*21f+16f,0,0,1);
        drawMesh(sails,model);
        Matrix.setIdentityM(model,0);
        GLES20.glUniform1f(materialHandle,-2.25f);
        drawMesh(room,model);
        drawMesh(roof,model);
        drawMesh(pantry,model);
        drawCube(sink,6.25f,1.14f,Kitchen.SINK_Z,1,1,1,0);
        drawCube(hob,-6.25f,1.14f,Kitchen.STOVE_Z,1,1,1,0);
        drawCube(board,-6.18f,1.14f,-8.7f,1,1,1,0);
        GLES20.glUniform1f(materialHandle,-2f);
        for (int tier=0;tier<3;tier++) {
            for (int i=0;i<3-tier;i++) {
                float j=i-(2-tier)*.5f;
                drawCube(tier==2?fruitBucket:stackedBucket,
                        6.16f+.41f*j,1.14f+tier*.824f,Kitchen.STACK_Z+.88f*j,1,1,1,-65f);
            }
        }
        GLES20.glUniform1f(materialHandle,0f);
    }

    private static final int PLANKS = 24;
    private static final float RAIL_WIDTH = .12f;

    private float plankCenter(int index) {
        return 6f - index * RunnerGame.PLANK_LENGTH + game.getDistance() % RunnerGame.PLANK_LENGTH;
    }

    private void drawTable() {
        float distance = game.getDistance();
        int baseIndex = (int) Math.floor(distance / RunnerGame.PLANK_LENGTH);
        for (int index=0;index<PLANKS;index++) {
            Matrix.setIdentityM(model,0);
            Matrix.translateM(model,0,0,0,plankCenter(index));
            drawMesh(planks[(baseIndex+index)%planks.length],model);
        }
    }

    private void drawContactShadows() {
        GLES20.glDepthMask(false);
        for (RunnerGame.Obstacle item : game.getObstacles()) {
            if (item.z < -32f || item.z>8f) continue;
            if(item.kitchenEvent() && !item.across() && item.deployment(game.getSpeed())<1) continue;
            if(item.kind==RunnerGame.Obstacle.Kind.FORKS) {
                for(int sign=-1;sign<=1;sign+=2)
                    drawCubeAlpha(playerShadow,item.x+sign*1.6f,.016f,item.z,.71f,.018f,.4f,0,.28f);
            } else {
                drawCubeAlpha(playerShadow,item.x,.015f,item.z,item.width*1.34f,.018f,item.depth*1.22f,0,.26f);
            }
        }
        GLES20.glDepthMask(true);
    }

    private void drawKitchenEvent(RunnerGame.Obstacle o) {
        float speed=game.getSpeed(), t=o.deployment(speed), z=o.z;
        float side=o.x<0?-1:1;
        if(!projecting && !game.airborne() && o.eta(speed)<1.72f && z<0) {
            float pulse=.80f+.18f*(float)Math.cos(17f*game.getElapsed());
            int count=o.across()?1:0;
            for(int i=-count;i<=count;i++) {
                drawCubeAlpha(hazardTarget,o.x+i*RunnerGame.LANE_WIDTH,.024f,z+1.04f,
                        1,1,1,0,pulse);
            }
        }
        switch(o.kind) {
            case KNIFE:
                if(!projecting && !game.airborne() && o.rackLeader) {
                    drawCube(rack,0,0,z,1,1,1,0);
                    for(int i=0;i<RunnerGame.LANE_COUNT;i++) if((o.knifeMask&(1<<i))==0)
                        drawCube(knife,(i-1)*RunnerGame.LANE_WIDTH,3.96f,z+.42f,1,1,1,0);
                }
                if(projecting || !game.airborne() || t>=1) {
                    float drop=projecting?1:t*t;
                    float shake=t==0 && !projecting?4.7f*(float)Math.sin(game.getElapsed()*47+o.x):0;
                    Matrix.setIdentityM(model,0);
                    Matrix.translateM(model,0,o.x,3.96f*(1-drop)+3.6f,z+.42f*(1-drop));
                    Matrix.rotateM(model,0,shake,0,0,1);
                    Matrix.translateM(model,0,0,-3.6f,0);
                    drawMesh(knife,model);
                }
                break;
            case MIXER:
                float lift=projecting || game.airborne()?0:4*CharacterAnimation.smoothStep((z-.57f)/1.2f);
                drawCube(mixer,0,lift,z,1,1,1,0);
                for(int i=0;i<3;i++) {
                    float wx=RunnerGame.laneX(i);
                    if(i!=o.brokenLane) {
                        drawCube(whisk,wx,lift,z,1,1,1,i==1?-elapsed*620:elapsed*620);
                        continue;
                    }
                    drawCube(whisk,wx,lift-1.13f,z,1,1,1,22);
                    if(!projecting) for(int j=0;j<9;j++) {
                        float u=(game.getElapsed()*1.25f+j/9f)%1;
                        float r=.18f+.53f*u;
                        drawCubeAlpha(soot,wx+.19f*(float)Math.sin(u*9+j),lift+1.35f+u*2.35f,
                                z+.24f,r,r*1.14f,r,0,.92f*(1-u));
                    }
                }
                break;
            case PLATES:
                drawCube(plates,o.x,0,z,1,1,1,0);
                break;
            case TOAST:
                float launchX=side*KitchenHazards.STATION;
                if(!projecting) drawCube(toaster,launchX,0,z,1,1,1,0);
                for(int j=0;j<RunnerGame.Obstacle.SLICES;j++) {
                    float u=projecting?1:RunnerGame.Obstacle.toastProgress(
                            (RunnerGame.KITCHEN_START-o.eta(speed))/.64f,j);
                    if(u<=0) break;
                    float progress=CharacterAnimation.smoothStep((u-.14f)/.86f);
                    float y=.87f*(1-u)+(.1f+j*.20f)*u+10.5f*u*(1-u);
                    Matrix.setIdentityM(model,0);
                    Matrix.translateM(model,0,launchX+(o.x-launchX)*progress,y,z);
                    Matrix.rotateM(model,0,side*(j%3-1)*5*progress,0,1,0);
                    Matrix.rotateM(model,0,90*progress,1,0,0);
                    Matrix.scaleM(model,0,1,1,.415f);
                    Matrix.translateM(model,0,0,-.62f,0);
                    drawMesh(toast,model);
                }
                break;
            case TAP:
                if(projecting) {
                    drawCube(jetColumn,o.x,0,z,o.width,o.height,o.width,0);
                    break;
                }
                // Withdraw the arm after passing so it cannot hide the next row.
                float retract=CharacterAnimation.smoothStep((z-.98f)/1.14f);
                float x=o.x+side*retract*4f;
                drawCube(o.x==0?tapLong:tapShort,x,0,z,side,1,1,0);
                float h=o.height*CharacterAnimation.smoothStep(t)*(1-retract);
                if(h<.01f) break;
                GLES20.glUniform1f(materialHandle,-5);
                drawCubeAlpha(jetColumn,x,o.height-h,z,o.width,h,o.width,0,.91f);
                GLES20.glUniform1f(materialHandle,0);
                if(t>=1 && retract==0) {
                    drawCubeAlpha(waterFoam,x,.068f,z,1.12f,.14f,1.06f,0,.83f);
                    for(int i=0;i<9;i++) {
                        float u=(game.getElapsed()*3.4f+i*.38197f)%1f;
                        float r=.30f+u*.36f;
                        drawCube(i%3==0?waterFoam:dropMesh,x+r*(float)Math.cos(i*2.4),
                                .061f+1.48f*u*(1-u),z+r*(float)Math.sin(i*2.4),.088f,.131f,.088f,0);
                    }
                }
                break;
            case PIN:
                Matrix.setIdentityM(model,0);
                Matrix.translateM(model,0,0,o.height*.5f,z);
                Matrix.rotateM(model,0,90,0,0,1);
                Matrix.rotateM(model,0,-(float)Math.toDegrees(o.pinTravel/.52f),0,1,0);
                drawMesh(rollingPin,model);
                break;
            default: break;
        }
    }

    private void drawObstacles() {
        for (RunnerGame.Obstacle obstacle : game.getObstacles()) {
            if (obstacle.z < -80f || obstacle.z > 9f) {
                continue;
            }
            drawObstacle(obstacle);
        }
    }

    private void drawShots() {
        if(game.shots().isEmpty()) return;
        GLES20.glUniform1f(iceHandle,1f);
        projecting=true;
        for(RunnerGame.IceShot shot:game.shots()) {
            RunnerGame.Obstacle o=shot.source;
            if(o.kind==RunnerGame.Obstacle.Kind.PIN) {
                Matrix.setIdentityM(shotMatrix,0);
                Matrix.translateM(shotMatrix,0,0,0,shot.z-o.z);
                Matrix.setIdentityM(model,0);
                Matrix.translateM(model,0,0,.52f,o.z);
                Matrix.rotateM(model,0,90,0,0,1);
                Matrix.rotateM(model,0,-(float)Math.toDegrees(shot.z/.52f),0,1,0);
                drawMesh(rollingPin,model);
                continue;
            }
            float scale=Math.min(1,1.65f/Math.max(o.height,Math.max(o.width,o.depth)));
            Matrix.setIdentityM(shotMatrix,0);
            Matrix.translateM(shotMatrix,0,shot.x,shot.y,shot.z);
            Matrix.rotateM(shotMatrix,0,-360*shot.age/shot.duration,1,.32f,.22f);
            Matrix.scaleM(shotMatrix,0,scale,scale,scale);
            Matrix.translateM(shotMatrix,0,-o.x,-o.height*.5f,-o.z);
            drawObstacle(o);
        }
        projecting=false;
        GLES20.glUniform1f(iceHandle,0f);
    }

    private void drawObstacle(RunnerGame.Obstacle obstacle) {
        if(obstacle.kind==RunnerGame.Obstacle.Kind.ICE_WAVE) {
            drawCube(incomingWave,obstacle.x,0,obstacle.z,obstacle.width/7.5f,obstacle.height,obstacle.depth/1.4f,0);
            return;
        }
        if(obstacle.kitchenEvent()) {
            drawKitchenEvent(obstacle);
            return;
        }
        if (obstacle.kind == RunnerGame.Obstacle.Kind.FORKS) {
            drawForks(obstacle);
            return;
        }
        if (obstacle.kind == RunnerGame.Obstacle.Kind.CROUTON) {
            int variant = obstacle.x==0f ? 0 : 1;
            drawCube(croutons[variant],obstacle.x,obstacle.height*.5f,obstacle.z,
                    obstacle.width,obstacle.height,obstacle.depth,variant==0?-5f:5f);
            return;
        }
        boolean across = obstacle.kind == RunnerGame.Obstacle.Kind.PEPPER_CROSS;
        boolean along = obstacle.kind == RunnerGame.Obstacle.Kind.SALT_LONG;
        boolean pepper = across || obstacle.kind == RunnerGame.Obstacle.Kind.PEPPER;
        float length = across ? obstacle.width : along ? obstacle.depth : obstacle.height;
        float diameter = across || along ? obstacle.height : obstacle.width;
        Matrix.setIdentityM(playerRoot,0);
        Matrix.translateM(playerRoot,0,obstacle.x,obstacle.height*.5f,obstacle.z);
        if (along) Matrix.rotateM(playerRoot,0,90,1,0,0);
        if (across) Matrix.rotateM(playerRoot,0,-90,0,0,1);
        Matrix.translateM(playerRoot,0,0,-length*.5f,0);
        float neck = length * ShakerShape.neck(pepper);
        shakerPart(pepper?pepperBody:saltBody,0,0,0,diameter,neck,diameter);
        shakerPart(pepper?pepperCap:saltCap,0,neck,0,diameter*.92f,
                length-neck-(pepper?length*.06f:0),diameter*.92f);
        if (pepper) {
            shakerPart(pepperCap,0,length*.94f,0,diameter*.34f,length*.06f,diameter*.34f);
        } else {
            for(int i=0;i<5;i++) {
                double a=i*Math.PI*.4;
                shakerPart(shakerHole,.23f*(float)Math.cos(a),length,.23f*(float)Math.sin(a),
                        .105f,.026f,.105f);
            }
        }
    }

    private void shakerPart(Mesh mesh,float x,float y,float z,float w,float h,float d) {
        System.arraycopy(playerRoot,0,model,0,16);
        Matrix.translateM(model,0,x,y,z);
        Matrix.scaleM(model,0,w,h,d);
        drawMesh(mesh,model);
    }

    private void drawForks(RunnerGame.Obstacle obstacle) {
        drawFork(obstacle, -FORK_CROSS_ANGLE, -FORK_Z_OFFSET);
        drawFork(obstacle, FORK_CROSS_ANGLE, FORK_Z_OFFSET);
    }

    private void drawFork(RunnerGame.Obstacle obstacle, float angle, float zOffset) {
        Matrix.setIdentityM(model, 0);
        Matrix.translateM(model, 0, obstacle.x, FORK_ROOT_Y, obstacle.z + zOffset);
        Matrix.rotateM(model, 0, angle, 0f, 0f, 1f);
        Matrix.scaleM(model, 0, FORK_SCALE, FORK_SCALE, FORK_SCALE);
        drawMesh(forkMesh, model);
    }

    private void drawMatchaPickups() {
        for (RunnerGame.MatchaPickup matcha : game.getMatchaItems()) {
            if (matcha.z < -80f || matcha.z > (matcha.air?.8f:9f)) {
                continue;
            }
            float wave = (float)Math.sin(elapsed * 2.65f + matcha.phase);
            float lift = .23f + .065f * wave;
            float shade = .61f - .055f * wave;
            GLES20.glDepthMask(false);
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, matcha.x, .024f, matcha.z);
            Matrix.scaleM(model, 0, shade, .022f, shade);
            drawMesh(playerShadow, model, .20f - .045f * wave);
            GLES20.glDepthMask(true);

            // Pivot about the centre, keeping the print facing the approaching player.
            Matrix.setIdentityM(playerRoot, 0);
            Matrix.translateM(playerRoot, 0, matcha.x, lift + .44f + matcha.y-.85f, matcha.z);
            Matrix.rotateM(playerRoot, 0,
                    (float)Math.sin(elapsed * 1.65f + matcha.phase) * 28f, 0f, 1f, 0f);
            Matrix.rotateM(playerRoot, 0,
                    (float)Math.sin(elapsed * 2.2f + matcha.phase) * 4f, 0f, 0f, 1f);
            boolean bucket=matcha.bonus==Kind.BUCKET, cup=matcha.bonus==Kind.MATCHA;
            Matrix.translateM(playerRoot,0,0,cup||bucket?-.44f:.12f,0);
            GLES20.glUniform1f(materialHandle,cup?-1:bucket?-2:0);
            Mesh pickup;
            switch(matcha.bonus) {
                case FREEZE: pickup=freezeLabel; break;
                case FLIGHT: pickup=flightLabel; break;
                case VEGAN: pickup=veganLabel; break;
                case NO_SUGAR: pickup=sugarLabel; break;
                case BUCKET: pickup=fruitBucket; break;
                default: pickup=matchaCup;
            }
            drawMesh(pickup,playerRoot);
            GLES20.glUniform1f(materialHandle,0f);
        }
    }

    private void drawCoins() {
        for (RunnerGame.Coin coinItem : game.getCoinItems()) {
            if ((coinItem.air && (!game.airborne() || coinItem.z>.8f)) || coinItem.z < -80f || coinItem.z > 9f) {
                continue;
            }
            float bob = (float) Math.sin(elapsed * 3f + coinItem.phase) * 0.08f;
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, coinItem.x, coinItem.y + bob, coinItem.z);
            Matrix.rotateM(model, 0,
                    (float) Math.sin(elapsed * 2f + coinItem.phase) * 16f, 1f, 0f, 0f);
            Matrix.rotateM(model, 0, elapsed * 140f + coinItem.phase * 57.2958f, 0f, 1f, 0f);
            if (game.getBucketTime()>0f) {
                int variant = coinItem.green ? 3 : (int)(coinItem.phase*3f)%3;
                drawMesh(miniFruits[variant],model);
            } else drawMesh(coinItem.green ? greenCoin : coin, model);
        }
    }

    private void drawPlayer() {
        float runPhase = game.getRunPhase();
        boolean running = game.getState() == RunnerGame.State.RUNNING
                || game.getState() == RunnerGame.State.PAUSED;
        float roll = game.isRolling() ? 1f - game.getRollTime() / RunnerGame.ROLL_DURATION : 0f;
        float drawX = game.getPlayerX();
        boolean lost = game.getState()==RunnerGame.State.GAME_OVER;
        float t = game.lossTime();
        float rise = lost ? game.floodRise() : 0f;
        float z = lost ? game.driftZ() : RunnerGame.PLAYER_Z;
        float bob = (float)Math.sin(6.6f*t);
        float y = game.getPlayerY()*(1f-rise) + rise*(.46f + .084f*bob);
        if (lost) drawX = game.driftX();
        float clearance = 0f;
        for (RunnerGame.Obstacle fork : game.getObstacles()) {
            if (lost) break;
            boolean beaters=fork.kind==RunnerGame.Obstacle.Kind.MIXER;
            if (!beaters && fork.kind != RunnerGame.Obstacle.Kind.FORKS) continue;
            float dz = fork.z - RunnerGame.PLAYER_Z;
            float dx = beaters?0:game.getPlayerX() - fork.x;
            boolean exiting = fork.rolledUnder && dz >= .55f && game.getPlayerY() == 0f;
            if ((!game.isRolling() && !exiting) || Math.abs(dz) >= 1.65f) continue;
            float blend = CharacterAnimation.smoothStep((1.65f-Math.abs(dz))/1.1f)
                    * CharacterAnimation.smoothStep((RunnerGame.FORK_PASS_HALF_WIDTH+.3f-Math.abs(dx))/.3f);
            if (blend <= clearance) continue;
            clearance = blend;
            drawX = game.getPlayerX() - .86f*dx*blend;
            if (!game.isRolling()) roll = 1f;
        }
        roll = CharacterAnimation.forkRoll(roll, clearance);
        float shadowScale = Math.max(0.48f, 1f - game.getPlayerY() * 0.16f);
        GLES20.glDepthMask(false);
        Matrix.setIdentityM(model, 0);
        Matrix.translateM(model, 0, drawX, 0.035f, RunnerGame.PLAYER_Z);
        Matrix.scaleM(model, 0, 0.88f * shadowScale, 0.035f, 0.52f * shadowScale);
        if (rise<1f) drawMesh(playerShadow, model, .24f*(1f-rise));
        GLES20.glDepthMask(true);

        Matrix.setIdentityM(playerRoot, 0);
        Matrix.translateM(playerRoot, 0, drawX, y, z);
        if (lost) {
            Matrix.translateM(playerRoot,0,0,.76f,0);
            Matrix.rotateM(playerRoot,0, rise*(13f*bob-8f),0,0,1);
            Matrix.rotateM(playerRoot,0, rise*(-23f+8f*(float)Math.sin(5.3f*t)),1,0,0);
            Matrix.translateM(playerRoot,0,0,-.76f,0);
        }
        Matrix.scaleM(playerRoot, 0, 1f-.10f*clearance, 1f, 1f);
        Matrix.rotateM(playerRoot, 0,
                (game.getTargetX() - game.getPlayerX()) * -10f * (1f-clearance)*(1f-rise), 0f, 0f, 1f);
        float lean = running
                ? RunnerPose.lean(game.getSpeed(),game.getPlayerVelocityY())
                : -2f;
        Matrix.rotateM(playerRoot, 0, lean * (1f - CharacterAnimation.tuck(roll)), 1f, 0f, 0f);

        // Local +Z points to the viewer in the lobby. The runner travels along -Z.
        float yaw = CharacterAnimation.heading(game.getState() == RunnerGame.State.READY,
                game.getState() == RunnerGame.State.INTRO, game.getIntroTime());
        if (lost) yaw += 180f*CharacterAnimation.smoothStep((t-.12f)/1.1f)
                + rise*16f*(float)Math.sin(3.6f*t);
        fruitRenderer.punch=game.punch();
        fruitRenderer.flight=game.flightBlend();
        yaw+=fruitRenderer.punch*29;
        Matrix.rotateM(playerRoot, 0, yaw, 0f, 1f, 0f);
        GLES20.glUniform1f(alphaHandle, 1f);
        GLES20.glUniform1f(iceHandle,game.freezeSeconds()>0?1:0);
        fruitRenderer.draw(
                playerRoot,
                runPhase,
                (game.getPlayerX() - game.getTargetX())*(1f-rise),
                game.getPlayerVelocityY()*(1f-rise),
                game.getPlayerY()*(1f-rise),
                game.getJumpChargeTime() / RunnerGame.MAX_JUMP_CHARGE,
                roll,
                running,
                modelHandle,
                positionHandle,
                normalHandle,
                colorHandle
        );
        GLES20.glUniform1f(iceHandle,0);
        if(game.airborne()) {
            GLES20.glDepthMask(false);
            for(int i=0;i<16;i++) {
                float u=(elapsed*2.7f+i*.38197f)%1f;
                float r=(.16f+.28f*u)*game.flightBlend();
                drawCubeAlpha(i%5==0?particleGold:waterFoam,drawX+(i%2==0?1:-1)*(.22f+.34f*u),
                        y+.26f-.83f*u,z+.24f+2.7f*u,r,r,r*1.8f,0,.84f*(1-u));
            }
            GLES20.glDepthMask(true);
        }
    }

    private void drawIncomingWaves() {
        GLES20.glDepthMask(false);
        for (RunnerGame.Wave wave : game.getWaveItems()) {
            if (wave.z < -80f || wave.z > 9f) {
                continue;
            }
            boolean redirected = wave.matchaRedirectTime > 0f;
            Mesh waveMesh = redirected ? incomingMatchaWave : incomingWave;
            Mesh foamMesh = redirected ? matchaFoam : waterFoam;
            if(!redirected && !wave.jumpable && wave.z > -34f && wave.z < 0f) {
                float laneX=RunnerGame.laneX(wave.firstLane==0?RunnerGame.LANE_COUNT-1:0);
                for(int i=0;i<3;i++) {
                    float z=wave.z+.9f+i*.65f;
                    for(int side=-1;side<=1;side+=2)
                        drawCubeAlpha(matchaFoam,laneX+side*.17f,.036f,z,.46f,.022f,.1f,-side*32,.94f);
                }
            }
            float strength=wave.strength();
            if (strength<.005f) continue;
            float height=wave.height*strength;
            float width=wave.width*(float)Math.sqrt(strength);
            float animation = elapsed * (3.5f + wave.motionSpeed.multiplier * 2f);
            float surge = (float) Math.sin(animation + wave.phase) * .10f * strength;
            float depthScale = wave.depth * strength / 1.4f;
            surge -= .74f*depthScale;
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, wave.x, 0f, wave.z - 0.18f + surge);
            Matrix.scaleM(model, 0, width / 7.5f, height * 0.94f, depthScale);
            drawMesh(waveMesh, model, 0.42f*strength);
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, wave.x, 0f, wave.z + surge);
            Matrix.scaleM(model, 0, width / 7.5f, height, depthScale);
            drawMesh(waveMesh, model, (wave.jumpable ? 0.84f : 0.90f)*strength);

            // A second line of bubbles follows the curled lip, not the flat base.
            int foamCount = wave.laneCount * 5;
            float segmentWidth = width / foamCount;
            float foamHeight = (wave.jumpable ? .14f : .32f)*strength;
            for (int index = 0; index < foamCount; index++) {
                float foamX = wave.x - width * 0.5f + segmentWidth * (index + 0.5f);
                float crest = (float) Math.sin(animation * 1.3f + wave.phase + index * 0.7f);
                float foamY = height * (0.88f + crest * 0.08f);
                float foamZ = wave.z + surge + depthScale
                        * (1.05f + (float) Math.cos(animation + index) * 0.15f);
                drawCubeAlpha(foamMesh, foamX, foamY, foamZ,
                        segmentWidth * 1.4f, foamHeight, .27f,
                        crest * 0.12f, 0.90f*strength);
                if(!wave.jumpable) {
                    float rise=(elapsed*.78f + index*.38197f + wave.phase)%1f;
                    float size=(.045f+.095f*rise)*strength;
                    drawCubeAlpha(foamMesh,foamX,height*rise*.83f,
                            wave.z+.09f+surge+.65f*depthScale*rise,size,size*1.5f,size,0,.6f);
                }
                if (index % 2 == 0) {
                    float sprayY = height * (1.02f
                            + (float) Math.sin(animation * 1.5f + index) * 0.12f);
                    float sprayZ = wave.z + surge + depthScale
                            * (1.15f + (float) Math.cos(animation * 1.2f + index) * 0.20f);
                    drawCubeAlpha(foamMesh, foamX, sprayY, sprayZ,
                            foamHeight*.53f, foamHeight*.7f, foamHeight*.53f, 0f, 0.87f);
                }
            }
            drawCubeAlpha(foamMesh, wave.x, 0.08f, wave.z + surge + depthScale * 0.15f,
                    width, .08f*strength, .22f*strength, 0f, .65f*strength);
        }
        GLES20.glDepthMask(true);
    }

    private void drawWater() {
        RunnerGame.State state = game.getState();
        if (state == RunnerGame.State.READY) return;
        boolean intro=state==RunnerGame.State.INTRO;
        float t=game.getIntroTime();
        float fraction=intro ? flow.landed(t) : 1f;
        if (fraction<=.0001f) return;
        float radius=(float)Math.sqrt(fraction);
        float spread=intro ? radius*(.48f+.52f*CharacterAnimation.smoothStep((t-1.54f)/1.25f)) : 1f;
        float width=(BOARD_WIDTH-2f*RAIL_WIDTH)*spread;
        float center=0;
        float front=intro ? 3.04f+(game.getWaterZ()-3.04f)*spread : game.getWaterZ();
        float length=radius*(.29f+.71f*spread);
        float depth=fraction/(spread*length);
        float base=.06f*depth-.025f;
        boolean flooding=state==RunnerGame.State.GAME_OVER;
        float rise=flooding ? game.floodRise() : 0f;
        GLES20.glDepthMask(false);
        GLES20.glUniform1f(edgeHandle,front);
        GLES20.glUniform1f(materialHandle,-7);
        if (flooding) {
            base+=.76f*rise;
            // Each water patch shares its lateral bounds and Z limits with one plank.
            // Sample motion in world coordinates so neighbouring edges always coincide.
            GLES20.glUniform3f(floodHandle,1f,front,elapsed*4.5f);
            for (int i=0;i<PLANKS;i++) {
                float middle=plankCenter(i);
                float end=middle+RunnerGame.PLANK_LENGTH*.5f;
                if (end<=front) break;
                float start=Math.max(front,middle-RunnerGame.PLANK_LENGTH*.5f);
                Matrix.setIdentityM(model,0);
                Matrix.translateM(model,0,0,base+.025f,start);
                Matrix.scaleM(model,0,width/7.5f,1f,(end-start)/8f);
                drawMesh(floodTile,model,.82f+.15f*rise);
            }
            GLES20.glUniform3f(floodHandle,0,0,0);
        } else {
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model,0,center,base,front);
            Matrix.scaleM(model,0,width/7.5f,1f,length);
            GLES20.glUniform3f(floodHandle,.58f*radius,front,elapsed*4.5f);
            drawMesh(water,model,.85f);
            GLES20.glUniform3f(floodHandle,0,0,0);
        }
        GLES20.glUniform1f(materialHandle,0);
        if (rise>0) drawWake(base, rise);
        GLES20.glDepthMask(true);
    }

    private void drawWake(float base, float rise) {
        float t=game.lossTime();
        float x=game.driftX();
        for (int i=0;i<18;i++) {
            float age=(elapsed*1.35f+i*.38197f)%1f;
            int side=(i%2==0) ? -1 : 1;
            float size=(1f-age)*.20f+.055f;
            float dz=.14f+age*(.85f+.85f*t);
            drawCubeAlpha(waterFoam,x+side*(.35f+age*.84f),base+.10f+.038f*(float)Math.sin(i+t*7f),
                    game.driftZ()+dz,size,.052f,size*1.85f,side*27f,rise*(1f-age)*.92f);
        }
    }

    private final GlassPour pour = new GlassPour();
    private final GlassPour.Flow flow = new GlassPour.Flow(pour);

    private final GlassPour.Jet jet=new GlassPour.Jet();

    private void drawGlass() {
        if (game.getState()!=RunnerGame.State.INTRO) return;
        float t=game.getIntroTime();
        if (t>3.15f) return;
        pour.pose(game.getGlassAngle());
        float slide=Math.max(0,t-2.2f)*4f;
        float scale=GlassPour.SCALE;
        float fade=1-CharacterAnimation.smoothStep((t-2.45f)/.70f);
        drawOrange(t);
        GLES20.glDepthMask(false);
        drawCubeAlpha(playerShadow,0,.012f,pour.z+slide-1.83f*pour.sin,
                2.68f,.02f,2.38f+1.6f*pour.sin,0,.26f*fade);
        Matrix.setIdentityM(playerRoot,0);
        Matrix.translateM(playerRoot,0,0,pour.y,pour.z+slide);
        // Map the local tilt plane onto the track: local -X becomes world -Z.
        Matrix.rotateM(playerRoot,0,-90,0,1,0);
        Matrix.rotateM(playerRoot,0,game.getGlassAngle(),0,0,1);
        Matrix.scaleM(playerRoot,0,scale,scale,scale);
        Mesh liquid=pour.liquid();
        GLES20.glUniform1f(materialHandle,-5);
        if(liquid!=null) drawMesh(liquid,playerRoot,.81f);
        GLES20.glUniform1f(materialHandle,-6);
        drawMesh(glass,playerRoot,fade);
        GLES20.glUniform1f(materialHandle,0);
        drawPourStream(t);
        GLES20.glDepthMask(true);
    }

    private void drawOrange(float t) {
        float dt=t-TipMotion.HIT;
        if(dt>1.1f) return;
        // A fruit falls from the side, strikes the rear rim and bounces off.
        float x=1.57f+(dt<0?-5.7f:2.9f)*dt;
        float z=GlassPour.Z+1.48f+(dt<0?-2.8f:.74f)*dt;
        float y=3.48f+(dt<0?-9f:2.1f)*dt-9f*dt*dt;
        Matrix.setIdentityM(model,0);
        Matrix.translateM(model,0,x,y,z);
        Matrix.rotateM(model,0,23f-208f*dt,0,0,1);
        drawMesh(orange,model);
    }

    private void drawPourStream(float time) {
        if(time<GlassPour.Flow.BEGIN || time>2.25f) return;
        Mesh sheet=jet.update(flow,pour,time);
        if(sheet!=null) {
            GLES20.glUniform1f(materialHandle,-5);
            Matrix.setIdentityM(model,0);
            drawMesh(sheet,model,.87f);
            GLES20.glUniform1f(materialHandle,0);
        }
        if(jet.impact<=0) return;
        float energy=Math.min(1f,jet.impact*6f);
        for(int i=0;i<24;i++) {
            float u=(time*2.9f+i*.38197f)%1f;
            float r=.19f+.75f*u, size=(.148f-.087f*u)*energy;
            drawCubeAlpha(i%3==0?waterFoam:dropMesh,
                    r*(float)Math.sin(i*2.4),.09f+1.9f*u*(1-u)*energy,
                    jet.landingZ+r*(float)Math.cos(i*2.4),size,1.52f*size,size,0,.92f);
        }
    }

    private void drawParticles() {
        GLES20.glDepthMask(false);
        for (RunnerGame.Particle particleItem : game.getParticles()) {
            float lifeRatio = particleItem.life / particleItem.maxLife;
            if(particleItem.color==RunnerGame.ICE) {
                float size=.08f+.11f*lifeRatio;
                Matrix.setIdentityM(model,0);
                Matrix.translateM(model,0,particleItem.x,particleItem.y,particleItem.z);
                Matrix.rotateM(model,0,lifeRatio*540+particleItem.x*60,1,.2f,1);
                Matrix.scaleM(model,0,size,2.4f*size,.68f*size);
                drawMesh(particleItem.velocityY>2?iceShard:waterFoam,model,Math.min(1,lifeRatio*2));
                continue;
            }
            if (particleItem.color == RunnerGame.MATCHA_SMOKE) {
                float size = .16f + .49f*(1f-lifeRatio*lifeRatio);
                Matrix.setIdentityM(model, 0);
                Matrix.translateM(model, 0, particleItem.x, particleItem.y, particleItem.z);
                Matrix.scaleM(model, 0, size, size*.86f, size);
                drawMesh(matchaSmoke, model, .57f*lifeRatio*lifeRatio);
                continue;
            }
            if (particleItem.color == RunnerGame.MATCHA_GREEN) {
                float scale = 0.22f * (0.35f + lifeRatio * 0.65f);
                Matrix.setIdentityM(model, 0);
                Matrix.translateM(model, 0, particleItem.x, particleItem.y, particleItem.z);
                Matrix.scaleM(model, 0, scale, scale, scale);
                drawMesh(matchaBubble, model, 0.20f + lifeRatio * 0.65f);
                continue;
            }
            Mesh mesh = particleGold;
            if (particleItem.color == 0xE85A68) {
                mesh = particleRed;
            } else if (particleItem.color == 0xF3A0A8) {
                mesh = particlePink;
            }
            float scale = 0.07f * lifeRatio;
            drawCube(mesh, particleItem.x, particleItem.y, particleItem.z,
                    scale, scale, scale, elapsed * 100f);
        }
        GLES20.glDepthMask(true);
    }

    private void drawLocalMeshAlpha(
            Mesh mesh,
            float x,
            float y,
            float z,
            float scaleX,
            float scaleY,
            float scaleZ,
            float angleZ,
            float alpha
    ) {
        Matrix.setIdentityM(local, 0);
        Matrix.translateM(local, 0, x, y, z);
        Matrix.rotateM(local, 0, angleZ, 0f, 0f, 1f);
        Matrix.scaleM(local, 0, scaleX, scaleY, scaleZ);
        Matrix.multiplyMM(model, 0, playerRoot, 0, local, 0);
        drawMesh(mesh, model, alpha);
    }

    private void drawCube(
            Mesh mesh,
            float x,
            float y,
            float z,
            float scaleX,
            float scaleY,
            float scaleZ,
            float angleY
    ) {
        drawCubeAlpha(mesh, x, y, z, scaleX, scaleY, scaleZ, angleY, 1f);
    }

    private void drawCubeAlpha(
            Mesh mesh,
            float x,
            float y,
            float z,
            float scaleX,
            float scaleY,
            float scaleZ,
            float angleY,
            float alpha
    ) {
        Matrix.setIdentityM(model, 0);
        Matrix.translateM(model, 0, x, y, z);
        Matrix.rotateM(model, 0, angleY, 0f, 1f, 0f);
        Matrix.scaleM(model, 0, scaleX, scaleY, scaleZ);
        drawMesh(mesh, model, alpha);
    }

    private void drawCylinder(Mesh mesh, float x, float y, float z, float scale) {
        drawCylinder(mesh, x, y, z, scale, scale, scale);
    }

    private void drawCylinder(
            Mesh mesh,
            float x,
            float y,
            float z,
            float scaleX,
            float scaleY,
            float scaleZ
    ) {
        Matrix.setIdentityM(model, 0);
        Matrix.translateM(model, 0, x, y, z);
        Matrix.scaleM(model, 0, scaleX, scaleY, scaleZ);
        drawMesh(mesh, model);
    }

    private void drawMesh(Mesh mesh, float[] modelMatrix) {
        drawMesh(mesh, modelMatrix, 1f);
    }

    private void drawMesh(Mesh mesh, float[] modelMatrix, float alpha) {
        if(projecting) {
            Matrix.multiplyMM(shotModel,0,shotMatrix,0,modelMatrix,0);
            modelMatrix=shotModel;
        }
        GLES20.glUniformMatrix4fv(modelHandle, 1, false, modelMatrix, 0);
        GLES20.glUniform1f(alphaHandle, alpha);
        mesh.draw(positionHandle, normalHandle, colorHandle);
    }

    private int createProgram(String vertexSource, String fragmentSource) {
        int vertexShader = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource);
        int fragmentShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource);
        int linkedProgram = GLES20.glCreateProgram();
        GLES20.glAttachShader(linkedProgram, vertexShader);
        GLES20.glAttachShader(linkedProgram, fragmentShader);
        GLES20.glLinkProgram(linkedProgram);
        int[] linkStatus = new int[1];
        GLES20.glGetProgramiv(linkedProgram, GLES20.GL_LINK_STATUS, linkStatus, 0);
        if (linkStatus[0] == 0) {
            String message = GLES20.glGetProgramInfoLog(linkedProgram);
            GLES20.glDeleteProgram(linkedProgram);
            throw new RuntimeException("Erreur de linkage OpenGL: " + message);
        }
        GLES20.glDeleteShader(vertexShader);
        GLES20.glDeleteShader(fragmentShader);
        return linkedProgram;
    }

    private int compileShader(int type, String source) {
        int shader = GLES20.glCreateShader(type);
        GLES20.glShaderSource(shader, source);
        GLES20.glCompileShader(shader);
        int[] compileStatus = new int[1];
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compileStatus, 0);
        if (compileStatus[0] == 0) {
            String message = GLES20.glGetShaderInfoLog(shader);
            GLES20.glDeleteShader(shader);
            throw new RuntimeException("Erreur de compilation OpenGL: " + message);
        }
        return shader;
    }
}
