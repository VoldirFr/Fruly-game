package fruly.game;

/** Emblem in cup coordinates, clipped to the green paper band on the front. */
final class CupPrint {
    private CupPrint() {}
    static final String GLSL =
            "uniform sampler2D uLabel;\n" +
            "vec3 bucketInk(vec3 c,vec3 p){\n" +
            "  if(p.y>.65 && p.y<.75 && length(p.xz)>.44) return c*(.92+.08*cos(72.*atan(p.x,p.z)));\n" +
            "  if(p.z<=0. || p.y<.087 || p.y>.605 || abs(p.x)>.33) return c;\n" +
            "  vec2 uv=vec2(.5+atan(p.x,p.z)/1.54,(.605-p.y)/.518);\n" +
            "  if(uv.x<0. || uv.x>1.) return c;\n" +
            "  return texture2D(uLabel,uv).rgb;\n" +
            "}\n" +
            "vec3 cupInk(vec3 c,vec3 p){\n" +
            "  if(p.z<0.2 || c.r>0.25 || p.y<0.26 || p.y>0.60) return c;\n" +
            "  vec2 q=vec2(atan(p.x,p.z)*1.91,(p.y-0.43)*6.25);\n" +
            "  float r=length(q);\n" +
            "  vec3 ivory=vec3(1.,0.97,0.84);\n" +
            "  c=mix(c,ivory,1.-smoothstep(.022,.048,abs(r-.88)));\n" +
            "  vec2 a=q-vec2(.21,.14); vec2 b=q-vec2(-.23,.02);\n" +
            "  float u=dot(a,vec2(.58,.815)); float v=dot(a,vec2(.815,-.58));\n" +
            "  float l=dot(b,vec2(-.72,.694)); float w=dot(b,vec2(.694,.72));\n" +
            "  float leaf=abs(v)+1.45*u*u; float bud=abs(w)+1.85*l*l;\n" +
            "  c=mix(c,vec3(.75,.92,.44),1.-smoothstep(.155,.19,bud));\n" +
            "  float stem=max(abs(q.x-.24*q.y)-.035,abs(q.y+.30)-.20);\n" +
            "  return mix(c,ivory,1.-smoothstep(-.018,.018,min(stem,leaf-.205)));\n" +
            "}\n";
}
