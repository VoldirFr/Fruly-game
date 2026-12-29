package fruly.game;

/** Identical cel shading for menu and track. Pores use object coordinates so
 * their positions follow the flesh as it turns and stretches. */
final class FruitShader {
    static final String VERTEX =
            "varying vec3 vLocal;\n" +
            "varying vec3 vNormal;\n" +
            "varying float vFacing;\n";
    static final String FRAGMENT = VERTEX +
            "uniform float uFruit;\n" +
            "vec3 paint(vec3 albedo) {\n" +
            "  vec3 n=normalize(vNormal);\n" +
            "  float key=dot(n,normalize(vec3(-0.49,0.79,0.56)));\n" +
            "  vec3 tone=mix(vec3(.64,.53,.74),vec3(.98,.94,.98),smoothstep(-.27,.16,key));\n" +
            "  tone+=vec3(.15,.16,.1)*smoothstep(.18,.95,key);\n" +
            "  vec3 c=albedo*tone;\n" +
            "  if(uFruit<1.5){\n" +
            "    vec3 q=vLocal*22.;\n" +
            "    q+=.24*sin(q.yzx*2.7+q.zxy);\n" +
            "    vec3 d=fract(q)-.5;\n" +
            "    float dist=dot(d,d);\n" +
            "    c*=.77+.23*smoothstep(.02,.135,dist);\n" +
            "    c+=vec3(.11,.084,.055)*(1.-smoothstep(.0,.04,abs(dist-.135)));\n" +
            "  } else { c+=.13*albedo*smoothstep(.90,1.,key); }\n" +
            "  float edge=clamp(vFacing,0.,1.);\n" +
            "  c+=vec3(.26,.205,.135)*(1.-smoothstep(.18,.53,edge))*max(0.,n.y+.32);\n" +
            "  return mix(c*vec3(.43,.34,.54),c,smoothstep(.04,.25,edge));\n" +
            "}\n";

    private FruitShader() {}
}
