'use strict';
// Bewegte Hintergründe für Start- und Pausen-Bild. Alles wird live gerechnet, es gibt keine Videodateien.
const Bilder = (() => {
	const KOPF = `precision highp float;uniform vec2 r;uniform float t;
float h1(vec2 p){p=fract(p*vec2(123.34,456.21));p+=dot(p,p+45.32);return fract(p.x*p.y);}
vec2 h2(vec2 p){float n=h1(p);return vec2(n,h1(p+n+7.1));}
float no(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(h1(i),h1(i+vec2(1,0)),f.x),mix(h1(i+vec2(0,1)),h1(i+vec2(1,1)),f.x),f.y);}
float fb(vec2 p){float v=0.,a=.5;for(int i=0;i<5;i++){v+=a*no(p);p=mat2(1.6,1.2,-1.2,1.6)*p+3.1;a*=.5;}return v;}
mat2 ro(float a){float s=sin(a),c=cos(a);return mat2(c,-s,s,c);}
float sterne(vec2 p,float k){p*=k;vec2 i=floor(p),f=fract(p)-.5,o=(h2(i)-.5)*.7;float n=h1(i+3.3);return smoothstep(.09*n+.02,0.,length(f-o))*step(.72,n)*(.55+.45*sin(t*(1.+n*3.)+n*90.));}
vec3 zellen(vec2 x){vec2 n=floor(x),f=fract(x),mg=vec2(0),mr=vec2(0);float d=8.;
for(int j=-1;j<=1;j++)for(int i=-1;i<=1;i++){vec2 g=vec2(i,j),o=.5+.38*sin(t*.12+6.28*h2(n+g)),v=g+o-f;float q=dot(v,v);if(q<d){d=q;mr=v;mg=g;}}
float e=8.;for(int j=-2;j<=2;j++)for(int i=-2;i<=2;i++){vec2 g=mg+vec2(i,j),o=.5+.38*sin(t*.12+6.28*h2(n+g)),v=g+o-f;if(dot(mr-v,mr-v)>.0001)e=min(e,dot(.5*(mr+v),normalize(v-mr)));}
return vec3(sqrt(d),e,h1(n+mg));}
float berg(float x,float s){return fb(vec2(x*s,s*7.))*.34;}
`;
	const B = {
		eis: ['Eis', ['#ffffff', '#9be6ff', '#1b8fe0'], `
vec2 z=p*2.6+vec2(t*.05,t*.03);z+=.22*fb(z*1.6);vec3 a=zellen(z),b=zellen(z*.55+4.+p*.5);
c=mix(vec3(.01,.05,.15),vec3(.05,.36,.68),fb(z*.7+a.z*5.));
c+=vec3(.05,.25,.5)*smoothstep(.3,0.,b.y);c+=vec3(.25,.65,1.)*pow(smoothstep(.34,0.,a.y),4.)*.7+vec3(.8,.97,1.)*smoothstep(.025,0.,a.y)*.75;
c+=vec3(.5,.85,1.)*pow(.5+.5*sin(a.z*50.+t*.7+p.x*2.),18.)*.35*smoothstep(0.,.3,a.y);c+=vec3(.8,.95,1.)*(sterne(p+vec2(t*.01,t*.025),14.)+sterne(p*1.3+vec2(-t*.012,t*.02),9.))*.8;`],
		nordlicht: ['Polarlicht', ['#ffffff', '#9dffd6', '#1aa87c'], `
float see=-.24;vec2 w=p;float u=step(p.y,see);if(u>.5){w.y=2.*see-p.y;w.x+=(no(vec2(p.x*9.,p.y*60.+t*.9))-.5)*.05*(1.+(see-p.y)*5.);}
c=mix(vec3(.02,.05,.12),vec3(.005,.01,.05),w.y+.5)+vec3(.9,.95,1.)*sterne(w,26.)*.9*(1.-u);
for(int i=0;i<4;i++){float k=float(i),y=-.06+k*.085+.11*sin(w.x*(1.5+k*.4)+t*.16+k*2.1)+.13*(fb(vec2(w.x*1.5+k*9.,t*.07))-.5),d=w.y-y,s=.35+.65*no(vec2(w.x*24.+t*.7+k*31.,d*2.+t*.1))*(.5+no(vec2(w.x*5.-t*.3,k)));
float a=smoothstep(-.03,.02,d)*exp(-max(d,0.)*(5.-k*.6))*s;c+=a*mix(vec3(.1,1.,.5),vec3(.5,.18,1.),clamp(d*3.6+k*.12,0.,1.))*.62;}
float m=-.235+berg(w.x+3.,1.6)*.75-.03,m2=-.24+berg(w.x+8.,2.9)*.42;c=mix(c,vec3(.02,.06,.09)+c*.12,smoothstep(.003,-.003,w.y-m));c=mix(c,vec3(.006,.018,.03),smoothstep(.003,-.003,w.y-m2));
if(u>.5)c=c*.62+vec3(.0,.015,.03);`],
		galaxie: ['Galaxie', ['#ffffff', '#ffc6f4', '#a24be0'], `
vec2 z=ro(.45)*p;z.y*=1.9;float d=length(z),a=atan(z.y,z.x),s=a*2.+log(d+.04)*4.6+t*.1;vec2 k=ro(-log(d+.06)*2.3-t*.05)*z;
float n=fb(k*5.+2.),arm=pow(.5+.5*cos(s),1.7)*exp(-d*2.1)*(.35+1.3*n);
c=vec3(.008,.006,.03)+vec3(.05,.015,.1)*fb(p*2.+t*.015);c+=arm*mix(vec3(1.,.55,.85),vec3(.2,.4,1.),clamp(d*1.5,0.,1.))*1.5;c+=vec3(1.,.85,.65)*exp(-d*9.)*1.3+vec3(.7,.35,.9)*exp(-d*3.2)*.3;
c*=1.-.55*smoothstep(.45,.75,fb(k*9.+6.))*exp(-d*1.5);vec2 e=ro(t*.01)*p;c+=(sterne(e,16.)+sterne(e+5.,30.)*.8)*vec3(.9,.92,1.)+sterne(e*1.1+9.,50.)*arm*2.5;`],
		lava: ['Lava', ['#fff6d8', '#ffb347', '#d93a0a'], `
vec2 z=p*2.3+vec2(t*.03,-t*.045);z+=.35*fb(z*2.);vec3 a=zellen(z),b=zellen(z*2.3+3.);float n=fb(z*6.),g=smoothstep(.16+.05*sin(t*.6+a.z*9.),0.,a.y+.03*n),f=smoothstep(.07,0.,b.y)*.45*smoothstep(.5,.0,a.y);
c=vec3(.05,.03,.035)*(.4+1.5*n)+vec3(.12,.03,.01)*smoothstep(.5,0.,a.y);float w=.72+.28*sin(t*.7+fb(z*1.3-t*.1)*9.);c+=vec3(1.,.2,.02)*g*1.1*w+vec3(1.,.62,.15)*pow(g,3.)*w+vec3(.8,.13,.01)*f*w;
for(int i=0;i<3;i++){float k=float(i);vec2 x=p*(7.+k*4.);x.y-=t*(.5+k*.25);x.x+=sin(x.y*.8+k)*.4;vec2 j=floor(x);float q=h1(j+k*17.);c+=vec3(1.,.5,.12)*smoothstep(.07,0.,length(fract(x)-.5-(h2(j)-.5)*.6))*step(.8,q)*(.6+.4*sin(t*5.+q*50.));}`],
		neon: ['Neon-Gitter', ['#ffffff', '#ff8be8', '#c81fd0'], `
float hz=-.06;if(p.y>hz){float y=p.y-hz;c=mix(vec3(.28,.03,.35),vec3(.015,.008,.07),smoothstep(0.,.5,y))+sterne(p,24.)*.7;vec2 s=p-vec2(0.,.16);float d=length(s),m=smoothstep(.262,.258,d);float l=step(.35+.5*clamp((.12-s.y)*2.2,0.,1.)-.5*step(.12,s.y),fract(s.y*17.-t*.25)+step(.1,s.y));
c+=vec3(1.,.2,.55)*exp(-max(d-.26,0.)*7.)*.45;c=mix(c,mix(vec3(1.,.13,.5),vec3(1.,.82,.25),clamp((s.y+.24)*2.1,0.,1.)),m*l);
float b=berg(p.x+1.,2.4)*(.3+abs(p.x)*.9);c=mix(c,vec3(.05,.01,.11),smoothstep(.002,-.002,y-b));c+=vec3(.2,.9,1.)*smoothstep(.006,0.,abs(y-b))*.8;}
else{float z=.16/(hz-p.y);vec2 g=vec2(p.x*z*4.2,z*2.6+t*.9),f=abs(fract(g)-.5),w=vec2(.018,.03)*(1.+z*.9);vec2 l=smoothstep(w*1.6,w*.2,.5-f),o=smoothstep(vec2(.3),vec2(0.),.5-f);float k=exp(-z*.16);c=vec3(.03,.005,.08)+vec3(.9,.1,.8)*(o.x*o.x+o.y*o.y)*.16*k+vec3(1.,.35,.95)*max(l.x,l.y)*k;c+=vec3(1.,.2,.55)*exp(-(hz-p.y)*16.)*.5*exp(-p.x*p.x*6.);}`],
		seide: ['Lila Wellen', ['#ffffff', '#dcb8ff', '#7a35e0'], `
c=mix(vec3(.05,.015,.13),vec3(.12,.03,.24),q.y);for(int i=0;i<7;i++){float k=float(i),y=-.36+k*.115+.13*sin(p.x*(1.3+k*.13)+t*(.22+k*.02)+k*.9)+.06*sin(p.x*3.1-t*.3+k*2.),d=y-p.y;float s=smoothstep(-.002,.004,d);vec3 f=mix(vec3(.3,.08,.72),vec3(1.,.38,.75),.5+.5*sin(k*.85+p.x*1.2+t*.1));
c=mix(c,c*.3+f*(.2+.95*exp(-max(d,0.)*7.)),s*.66);c+=f*smoothstep(.006,0.,abs(d))*.9+vec3(1.,.8,1.)*pow(.5+.5*sin(p.x*2.+k*2.+t*.5),9.)*smoothstep(.02,0.,abs(d))*.4;}c+=sterne(p+t*.01,18.)*.35;`],
		blueten: ['Kirschblüten', ['#ffffff', '#ffc4de', '#d6447f'], `
c=mix(vec3(1.,.56,.5),vec3(.2,.13,.42),smoothstep(-.3,.5,p.y));vec2 s=p-vec2(.42,.1);c+=vec3(1.,.72,.5)*exp(-length(s)*3.4)*.7;c=mix(c,vec3(1.,.93,.82),smoothstep(.1,.097,length(s)));
for(int i=0;i<4;i++){float k=float(i),b=-.17-k*.075+berg(p.x+k*5.+t*.006*(k+1.),1.2+k*.7)*(.85-k*.15);c=mix(c,mix(vec3(.72,.38,.55),vec3(.11,.05,.17),k/3.),smoothstep(.004,-.004,p.y-b));}
for(int i=0;i<6;i++){float k=float(i),g=9.-k*1.35;vec2 x=p*g;x.y+=t*(.5+k*.13);x.x+=t*.33+sin(x.y*.6+k*3.)*.5;vec2 j=floor(x);float n=h1(j+k*13.);vec2 f=ro(t*(.5+n)+n*40.)*(fract(x)-.5-(h2(j+k)-.5)*.5);f.x*=1.3+.9*sin(t*(1.+n)+n*20.);f.y+=f.x*f.x*2.;float u=k>3.5?.09:.02,d=length(f*vec2(1.,1.9));
c=mix(c,mix(vec3(1.,.55,.72),vec3(1.,.88,.93),n)*(1.-.35*smoothstep(.0,.2,d)),smoothstep(.19,.19-u-.01,d)*step(.62,n)*(k>3.5?.62:.95));}`],
		welt: ['Block-Welt', ['#ffffff', '#ffe3a8', '#e0782a'], `
vec3 o=vec3(sin(t*.06)*14.,17.+1.5*sin(t*.2),t*2.6),d=normalize(vec3(p.x+sin(t*.09)*.16,p.y-.27,.92));d.xz=ro(sin(t*.05)*.22)*d.xz;vec3 L=normalize(vec3(.5,.26,.8));float g=max(dot(d,L),0.);
vec3 sky=mix(vec3(1.,.6,.36),vec3(.2,.3,.62),smoothstep(-.02,.42,d.y))+vec3(1.,.55,.2)*pow(g,7.)*.5;vec2 sq=vec2(dot(d,normalize(cross(vec3(0,1,0),L))),d.y-L.y);sky=mix(sky,vec3(1.,.95,.78),step(max(abs(sq.x),abs(sq.y)),.055)*step(0.,dot(d,L)));
if(d.y>.03){vec2 w=floor((o.xz*.0+d.xz/d.y*5.+t*.06)*1.4);sky=mix(sky,vec3(1.,.87,.8),step(.66,no(w*.33))*.55*smoothstep(.03,.2,d.y));}
c=sky;vec3 v=floor(o),e=1./max(abs(d),1e-4),s=sign(d),m=(s*(v-o)+s*.5+.5)*e,n=vec3(0);float a=0.;
for(int i=0;i<150;i++){if(m.x<m.y&&m.x<m.z){a=m.x;m.x+=e.x;v.x+=s.x;n=vec3(-s.x,0,0);}else if(m.y<m.z){a=m.y;m.y+=e.y;v.y+=s.y;n=vec3(0,-s.y,0);}else{a=m.z;m.z+=e.z;v.z+=s.z;n=vec3(0,0,-s.z);}
if(v.y>24.&&s.y>0.)break;float l=floor(no(v.xz*.045)*15.+no(v.xz*.13+9.)*4.5);
if(v.y<=max(l,6.)){bool wa=l<6.;vec3 x=o+d*a,y=floor(fract(x)*8.);float k=h1(v.xz*1.7+v.y+(abs(n.y)>.5?y.xz:abs(n.x)>.5?y.zy:y.xy)*.131);vec3 f=wa?vec3(.16,.42,.7):l<7.5?vec3(.86,.76,.5):l>14.5?vec3(.93,.95,1.):n.y>.5?vec3(.35,.62,.2):(v.y>=l&&y.y>5.?vec3(.33,.57,.2):vec3(.45,.31,.2));
f*=.84+.28*k;f*=n.y>.5?1.:abs(n.x)>.5?.72:.55;f*=mix(vec3(.62,.62,.85),vec3(1.25,1.,.78),max(dot(n,L),0.)*1.4+.15);if(wa)f=mix(f,sky,.4);c=mix(sky,f,exp(-a*a*.00028));break;}}`],
		tiefsee: ['Tiefsee', ['#ffffff', '#8ff4ff', '#0a86b8'], `
c=mix(vec3(.0,.02,.07),vec3(.0,.3,.45),pow(q.y,1.6));vec2 o=p-vec2(.1,.75);float a=atan(o.x,-o.y);float l=pow(no(vec2(a*9.+t*.12,t*.1))*.6+no(vec2(a*21.-t*.17,3.))*.4,2.2);c+=vec3(.35,.9,.95)*l*smoothstep(1.5,.0,length(o))*.95;
vec2 z=p*3.;for(int i=0;i<3;i++){float k=float(i);z+=vec2(sin(z.y*1.7+t*.35+k),cos(z.x*1.6-t*.3+k*2.))*.5;}c+=vec3(.3,.9,1.)*pow(max(1.-abs(sin(z.x+z.y)),0.),7.)*.28*smoothstep(-.1,.5,p.y);
for(int i=0;i<3;i++){float k=float(i),b=-.36+k*-.05+berg(p.x+k*4.+t*.008*(k+1.),2.+k)*.5;float s=.03*sin(p.x*60.+k*9.)*no(vec2(p.x*30.,k));c=mix(c,vec3(.0,.09-.025*k,.14-.035*k),smoothstep(.006,-.006,p.y-b-s));}
for(int i=0;i<4;i++){float k=float(i);vec2 x=p*(5.+k*3.);x.y-=t*(.45-k*.06);x.x+=sin(x.y+k*4.)*.3;vec2 j=floor(x);float n=h1(j+k*9.),d=length(fract(x)-.5-(h2(j)-.5)*.5),R=.05+.12*n;c+=vec3(.6,.95,1.)*step(.91,n)*(smoothstep(.02,0.,abs(d-R))*.55+smoothstep(R,0.,d)*.12);}`],
		gold: ['Goldstaub', ['#ffffff', '#ffe08a', '#c98a1a'], `
c=mix(vec3(.07,.035,.02),vec3(.015,.008,.02),length(p));c+=vec3(.5,.25,.05)*fb(p*1.6+vec2(t*.04,-t*.03))*.35*exp(-length(p-vec2(0.,-.2))*1.6);
for(int i=0;i<4;i++){float k=float(i);vec2 x=p*(2.2+k*1.5)+vec2(sin(t*.07+k)*.5+k*3.7,-t*(.05+k*.015));vec2 j=floor(x);float n=h1(j+k*21.);vec2 f=fract(x)-.5-(h2(j+k)-.5)*.4;float R=.1+.2*n,d=length(f);c+=mix(vec3(1.,.5,.12),vec3(1.,.85,.5),n)*(smoothstep(R,R-.05,d)*.13+smoothstep(.03,0.,abs(d-R+.025))*.07)*step(.45,n)*(.55+.45*sin(t*.6+n*40.));}
for(int i=0;i<3;i++){float k=float(i);vec2 x=p*(9.+k*6.);x.y-=t*(.25+k*.1);x.x+=sin(x.y*.5+k*2.+t*.2)*.7;vec2 j=floor(x);float n=h1(j+k*9.),d=length(fract(x)-.5-(h2(j)-.5)*.6);c+=vec3(1.,.78,.35)*(smoothstep(.05,0.,d)+exp(-d*13.)*.35)*step(.66,n)*(.3+.7*pow(.5+.5*sin(t*(1.+n*2.)+n*70.),2.));}`],
		schnee: ['Winternacht', ['#ffffff', '#cfe2ff', '#4b74c9'], `
c=mix(vec3(.16,.24,.45),vec3(.015,.03,.1),smoothstep(-.25,.45,p.y))+sterne(p,24.)*.8;vec2 s=p-vec2(-.48,.26);float d=length(s);c+=vec3(.6,.75,1.)*exp(-d*5.)*.55;c=mix(c,vec3(.95,.97,1.)*(.86+.14*fb(s*26.)),smoothstep(.072,.069,d));
for(int i=0;i<4;i++){float k=float(i),sc=15.-k*3.3,x=p.x*sc+k*3.3+t*.02*(k+1.),I=floor(x),f=fract(x)-.5,n=h1(vec2(I,k)),base=-.13-k*.1+.03*sin(p.x*3.+k*2.),H=(.13+.1*n)*(1.+k*.36),y=(p.y-base)/H;float w=.46*(1.-y)*(.62+.38*fract(-y*4.5)),b=step(0.,y)*step(y,1.)*smoothstep(w+.03,w-.02,abs(f));vec3 T=mix(vec3(.13,.2,.36),vec3(.02,.035,.08),k/3.);
c=mix(c,T+vec3(.5,.62,.85)*smoothstep(.55,.95,fract(-y*4.5))*.32*(1.-k*.18),b);c=mix(c,mix(vec3(.42,.54,.8),vec3(.72,.82,1.),k/3.)*(.5+.25*k/3.+.2*no(vec2(p.x*5.,k))),smoothstep(.004,-.004,p.y-base));}
for(int i=0;i<6;i++){float k=float(i);vec2 x=p*(17.-k*2.5);x.y+=t*(.9+k*.12);x.x+=t*.25+sin(x.y*.5+k*2.)*.6;vec2 j=floor(x);float n=h1(j+k*11.);c+=vec3(.9,.95,1.)*smoothstep(.13,k>3.5?.0:.05,length(fract(x)-.5-(h2(j)-.5)*.6))*step(.72,n)*(k>3.5?.35:.7);}`],
		portal: ['Portal', ['#ffffff', '#e3b0ff', '#8a1fe0'], `
float d=length(p*vec2(.85,1.)),a=atan(p.y,p.x);vec2 z=ro(3.2/(d+.28)+t*.22)*p*3.4;float n=fb(z+fb(z*1.4-t*.14)*1.9),m=fb(z*2.1+7.+t*.1);
c=vec3(.06,.005,.14)+vec3(.45,.07,.95)*pow(n,1.7)*1.7+vec3(1.,.35,.95)*pow(m*n,2.4)*3.4;c*=.35+1.1*smoothstep(.0,.55,d);c+=vec3(.75,.4,1.)*exp(-d*6.5)*.95;c+=vec3(.9,.6,1.)*pow(max(.5+.5*sin(a*3.-log(d+.02)*5.-t*1.1),0.),10.)*.16*exp(-d*1.6);
for(int i=0;i<3;i++){float k=float(i),R=fract(-t*.07+k/3.);vec2 x=ro(k*2.+t*.1)*p/(R*1.6+.08)*3.;vec2 j=floor(x),f=fract(x)-.5-(h2(j+k)-.5)*.6;float e=h1(j+k*5.);c+=vec3(.95,.6,1.)*step(max(abs(f.x),abs(f.y)),.045)*step(.72,e)*sin(R*3.14)*.9;}`],
	};
	let cv, gl, prog = {}, tot = '';
	function start() {
		cv = document.createElement('canvas');
		gl = cv.getContext('webgl', { alpha: false, antialias: false, preserveDrawingBuffer: true });
		if (!gl) { tot = 'Die Grafikkarte kann das hier nicht'; return; }
		gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer());
		gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 3, -1, -1, 3]), gl.STATIC_DRAW);
		gl.enableVertexAttribArray(0); gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0);
	}
	function bauen(k) {
		const p = gl.createProgram(), sh = (t, s) => { const x = gl.createShader(t); gl.shaderSource(x, s); gl.compileShader(x); if (!gl.getShaderParameter(x, gl.COMPILE_STATUS)) throw Error(k + ': ' + gl.getShaderInfoLog(x)); gl.attachShader(p, x); };
		sh(gl.VERTEX_SHADER, 'attribute vec2 a;void main(){gl_Position=vec4(a,0,1);}');
		sh(gl.FRAGMENT_SHADER, KOPF + 'void main(){vec2 q=gl_FragCoord.xy/r,p=(gl_FragCoord.xy-.5*r)/r.y;vec3 c=vec3(0);' + B[k][2] + 'c*=1.-.3*dot(p,p);c+=(h1(gl_FragCoord.xy*.013)-.5)/200.;gl_FragColor=vec4(c,1);}');
		gl.bindAttribLocation(p, 0, 'a'); gl.linkProgram(p);
		return { p, r: gl.getUniformLocation(p, 'r'), t: gl.getUniformLocation(p, 't') };
	}
	/** Zeichnet ein Bild zur Zeit t (Sekunden) in ein normales 2D-Canvas. */
	function malen(ctx, k, t) {
		if (!cv) start();
		const w = ctx.canvas.width, h = ctx.canvas.height;
		if (tot || !B[k]) { ctx.fillStyle = '#123'; ctx.fillRect(0, 0, w, h); return; }
		if (cv.width !== w || cv.height !== h) { cv.width = w; cv.height = h; }
		const x = prog[k] ||= bauen(k);
		gl.viewport(0, 0, w, h); gl.useProgram(x.p); gl.uniform2f(x.r, w, h); gl.uniform1f(x.t, t);
		gl.drawArrays(gl.TRIANGLES, 0, 3);
		ctx.drawImage(cv, 0, 0);
	}
	return { malen, namen: Object.fromEntries(Object.entries(B).map(([k, v]) => [k, v[0]])), ton: k => (B[k] || B.eis)[1] };
})();
