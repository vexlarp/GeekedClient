#version 330

uniform sampler2D Sampler0;
in vec2 uv;
in vec2 gui;
in vec4 tint;
out vec4 fragColor;

#if GLASS_STYLE == 1
vec3 frost(vec2 at, vec2 d) {
    vec3 c = texture(Sampler0, at).rgb * 0.20;
    c += (texture(Sampler0, at + d * vec2(.93,.38)).rgb
        + texture(Sampler0, at - d * vec2(.93,.38)).rgb
        + texture(Sampler0, at + d * vec2(-.38,.93)).rgb
        + texture(Sampler0, at - d * vec2(-.38,.93)).rgb) * .12;
    c += (texture(Sampler0, at + d * vec2(.57,1.82)).rgb
        + texture(Sampler0, at - d * vec2(.57,1.82)).rgb
        + texture(Sampler0, at + d * vec2(-1.82,.57)).rgb
        + texture(Sampler0, at - d * vec2(-1.82,.57)).rgb) * .08;
    return c;
}
#endif

void main() {
#if GLASS_STYLE >= 8 && GLASS_STYLE <= 10
    vec2 point=uv*2.0-1.0;
    float rad=length(point);
    float edge=min(rad-.58,1.-rad);
#if GLASS_STYLE == 10
    float halfAngle=3.14159265/float(WHEEL_COUNT);
    edge=min(edge,-point.y*sin(halfAngle)-abs(point.x)*cos(halfAngle));
#endif
    float aa=max(fwidth(edge),.0001);
    float coverage=smoothstep(-aa*.5,aa*.5,edge);
    float border=(1.-smoothstep(.004,.012,edge))*texture(Sampler0,vec2(.5,.5)).a;
    vec3 fill=tint.rgb;
#if GLASS_STYLE == 9
    fill=.15*fill+vec3(.055,.042,.105)+.08*(1.-uv.y)
       +.18*exp(-abs(rad-.95)*28.)*max(-point.y,0.);
#endif
    fragColor=vec4(mix(fill,vec3(1.),border*.34),coverage*tint.a);
    return;
#else
    vec2 pixel = max(fwidth(gui),vec2(.01));
    vec2 halfSize = .5 * pixel / max(fwidth(uv),vec2(.00001));
    vec2 p = (uv * 2.0 - 1.0) * halfSize;
    float radius = min(halfSize.x,halfSize.y);
#if GLASS_STYLE < 2
    radius = min(radius,18.0);
#elif GLASS_STYLE == 4
    radius = min(radius,12.0);
#elif GLASS_STYLE == 11
    radius = min(radius, halfSize.x * (16.0 / 125.0));
#elif GLASS_STYLE == 7
    radius = min(radius, min(15.0, halfSize.y*.68));
#elif GLASS_STYLE == 5
    radius = min(radius,7.0);
#endif
    vec2 q = abs(p) - halfSize + radius;
    float inside = radius - length(max(q,0.0)) - min(max(q.x,q.y),0.0);
    float aa = max(fwidth(inside),pixel.x);
    float mask = smoothstep(-.5*aa,.5*aa,inside);
#if GLASS_STYLE == 5 || GLASS_STYLE == 6
    // Both gradients are evaluated per display pixel, including the rounded corners.
    float outline = (1.0-smoothstep(0.0,aa,inside))*texture(Sampler0,vec2(.5)).a;
#if GLASS_STYLE == 5
    vec3 palette = mix(vec3(1), tint.rgb, uv.x) * (1.0-uv.y);
#else
    vec3 palette = clamp(abs(fract(uv.x+vec3(0,2,1)/3.0)*6.0-3.0)-1.0,0.0,1.0);
#endif
    fragColor=vec4(mix(palette,vec3(1.0),.17*outline),mask*tint.a);
    return;
#endif
    vec2 normal = sign(p) * normalize(max(q,vec2(.0001)));
    float light = dot(normal,vec2(-.56,-.83));
    float spec = pow(max(light,0.0),5.0) + .57 * pow(max(-light,0.0),6.0);
    float rim = 1.0 - smoothstep(.62-aa*.5,.62+aa*.5,inside);
    float fresnel = exp(-.48*max(inside,0.0));
    float wave = exp(-11.0 * abs(uv.x + .26*uv.y - .24));
    vec3 pearl = vec3(.91,.91,1.0);
#if GLASS_STYLE != 1
    // A broad softbox reflection across the curved top edge.
    float reflection = texture(Sampler0, uv * vec2(.74,1.18) + vec2(.32,.43)).a;
#endif
#if GLASS_STYLE < 2
    vec3 base = vec3(.052,.048,.115) + tint.rgb * .14;
#if GLASS_STYLE == 1
    vec2 texel = 1.0 / vec2(textureSize(Sampler0,0));
    vec2 bend = normal * vec2(1.0,-1.0) * (8.0 * exp(-.16*max(inside,0.0)));
    vec2 screen = gl_FragCoord.xy * texel;
    vec3 scene = frost(screen - bend * texel / pixel, 1.65 * texel / pixel);
    base += scene * vec3(.32,.33,.36);
    float opacity = .94;
#else
    base += vec3(.075,.070,.116) * (1.0-uv.y) + .08 * pearl * reflection;
    float opacity = .79;
#endif
    base += pearl * (.105*wave*(1.0-uv.y) + .06*pow(1.0-uv.y,5.0));
    base += tint.rgb * .12 * smoothstep(.55,1.0,uv.x);
    float shine = rim*(.20+.68*spec+.25*wave) + fresnel*(.052+.22*spec);
#else
#if GLASS_STYLE == 11
    // Tint, cover light and rim share a single antialiased silhouette at every zoom.
    vec2 delta = (uv - vec2(.15,.16)) * vec2(2.5,1.8);
    float wash = exp(-dot(delta,delta));
    vec3 base = vec3(.068,.056,.109) + tint.rgb * (.085 + .31*wash)
              + pearl*(.068*wave+.088*pow(1.0-uv.y,3.0));
    float opacity = .81;
#elif GLASS_STYLE == 7
    vec3 base=vec3(.035,.032,.082)+tint.rgb*.15+pearl*(.095*wave+.105*pow(1.0-uv.y,3.0));
    float opacity=.80;
#elif GLASS_STYLE == 3
    float luminance = dot(tint.rgb,vec3(.21,.72,.07));
    vec3 base = tint.rgb * min(.94,.43/max(luminance,.01)) + vec3(.035,.032,.055);
    float opacity = .86;
#else
    vec3 base = tint.rgb * .60 + vec3(.12,.115,.18);
    float opacity = .115 + .16*pow(1.0-uv.y,3.0) + .055*wave;
#endif
    float shine = rim*(.17+.42*spec+.14*wave) + fresnel*(.025+.11*spec) + .11*reflection;
#endif
    // Keep highlights bright even on mostly transparent surfaces.
    float coat = clamp(shine,0.0,1.0);
    float a = mix(opacity,1.0,coat);
    vec3 color = mix(base,pearl,coat/max(a,.001));
    fragColor = vec4(color, a * mask * tint.a);
#endif
}
