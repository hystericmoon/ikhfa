/* Ikhfa's objects in Adwam's fluted glass. Scene: 500 x 500, x centred on 0. The gem is always the light. */
(function(){
const TAU=Math.PI*2, LENS=3.4;
function tones(o){
  const {hue=274,chroma=.125,goldHue=78,on=false}=o,dark=o.dark||on;
  const lv=on?[[.9,.3],[.8,.55],[.72,.7],[.64,.8],[.56,.85]]:dark?[[.42,.5],[.48,.8],[.43,.85],[.34,.72],[.25,.55]]:[[.86,.34],[.67,.72],[.5,.88],[.375,.78],[.29,.55]];
  const g=(l,k,a=1)=>`oklch(${Math.min(1,l)} ${chroma*k} ${hue} / ${a})`;
  return {dark,lv,glass:g,light:(l,k,a=1)=>`oklch(${dark?l-.06:l} ${.14*k} ${goldHue} / ${a})`,
    glow:(l,k,a,i)=>`oklch(${dark?l-.06:l} ${.14*k} ${goldHue-[0,4,14,30,52,60][i]} / ${a})`,shine:a=>g(.99,.12,a),sf:dark?.78:1,gf:dark?.85:1};
}
function P(f){const p=new Path2D();f(p);return p}
function gemPath(x,y,r){return P(p=>{const a=33*Math.PI/180,c=[[-1,-1],[1,-1],[1,1],[-1,1]].map(([u,v])=>[x+r*(u*Math.cos(a)-v*Math.sin(a)),y+r*(u*Math.sin(a)+v*Math.cos(a))]);
  const m=(a,b)=>[(a[0]+b[0])/2,(a[1]+b[1])/2];const s=m(c[3],c[0]);p.moveTo(...s);for(let i=0;i<4;i++)p.arcTo(...c[i],...c[(i+1)%4],r*.2);p.closePath()})}
function vert(x,t,b,st){const g=x.createLinearGradient(0,t,0,b);st.forEach(([o,c])=>g.addColorStop(o,c));return g}
function clip(x,p,f,rule){x.save();x.clip(p,rule||'nonzero');f();x.restore()}
function ring(a,b){const p=new Path2D(a);p.addPath(b);return p}
function strokes(x,p,n,step,c){x.strokeStyle=c;for(let i=1;i<=n;i++){x.lineWidth=i*step;x.stroke(p)}}

/** spec: levels [{p,top,bottom,tone}], glow {x,y,r,sx}, gem {x,y,r}, lit [paths], rib, extra(x,t) */
function pane(ctx,W,H,s,t){
  const k=Math.min(W/500,H/508), tx=W/2, ty=H-504*k;
  const place=c=>c.setTransform(k,0,0,k,tx,ty);
  const soft=new OffscreenCanvas(W,H), x=soft.getContext('2d'); place(x);
  const clipAll=P(p=>s.levels.forEach(l=>p.addPath(l.p)));
  s.levels.forEach((L,i)=>clip(x,L.p,()=>{
    const [l,c]=t.lv[Math.min(4,L.tone??i)];
    x.fillStyle=vert(x,L.top,L.bottom,[[0,t.glass(l-(i?.03:0),c)],[.45,t.glass(l,c)],[1,t.glass(Math.min(.95,l+(t.dark?.03:.2)),c*.9)]]);
    x.fillRect(-300,-30,600,570);
    if(i){const [ol,oc]=t.lv[Math.max(0,Math.min(4,L.tone??i)-1)];strokes(x,L.p,14,5,t.glass(ol,oc,t.dark?.05:.055))}
  }));
  (s.glows||[s.glow]).forEach(G=>clip(x,G.clip||clipAll,()=>{
    x.translate(G.x,G.y);x.scale(G.sx||1,G.sy||1);const f=t.gf*(G.a||1);
    // far light is added (screen), so gold over indigo turns to warm lilac and never to mud
    let g=x.createRadialGradient(0,0,0,0,0,G.r);
    [[0,.62,1,1],[.35,.5,.9,.75],[.65,.4,.6,.42],[1,.3,.3,0]].forEach(([o,l,c,a],i)=>g.addColorStop(o,`oklch(${l} ${.13*c} ${62-i*22} / ${a*f})`));
    x.globalCompositeOperation='screen';x.fillStyle=g;x.fillRect(-900,-900,1800,1800);
    x.globalCompositeOperation='source-over';g=x.createRadialGradient(0,0,0,0,0,G.r*(G.core||.62));
    [[0,.88,1,.98],[.35,.84,1.05,.88],[.62,.8,1,.5],[.84,.78,.8,.16],[1,.78,.6,0]].forEach(([o,l,c,a],i)=>g.addColorStop(o,t.light(l,c,a*f)));
    x.fillStyle=g;x.fillRect(-900,-900,1800,1800)}));
  ctx.setTransform(1,0,0,1,0,0);ctx.drawImage(soft,0,0);
  // ribs: each shape carries its own field, so the glass bends with it
  const src=x.getImageData(0,0,W,H).data,dark=t.dark;
  const shineC=[253,252,255],shadeC=dark?[8,10,38]:[18,22,66];
  const SH=[[0,dark?.2:.5],[.16,.1*t.sf],[.55,0],[1,0]],SD=[[0,0],[.55,0],[.86,dark?.2:.09],[1,dark?.34:.2]];
  const at=(T,f)=>{for(let i=1;i<T.length;i++)if(f<=T[i][0]){const A=T[i-1],B=T[i];return A[1]+(B[1]-A[1])*(f-A[0])/(B[0]-A[0])}return T[T.length-1][1]};
  const fields=s.levels.map((L,i)=>s.flute(L,i));
  const lay=new OffscreenCanvas(W,H),lx=lay.getContext('2d');
  ctx.setTransform(1,0,0,1,0,0);
  s.levels.forEach((L,i)=>{const F=fields[i],im=new ImageData(W,H),D=im.data;
    for(let py=0;py<H;py++)for(let px=0;px<W;px++){const o=(py*W+px)*4;if(!src[o+3])continue;
      const X=(px+.5-tx)/k,Y=(py+.5-ty)/k,u=F(X,Y);if(!isFinite(u))continue;
      const e=.6,gx=(F(X+e,Y)-F(X-e,Y))/(2*e),gy=(F(X,Y+e)-F(X,Y-e))/(2*e),g2=gx*gx+gy*gy;
      let q=Math.floor(u),f=u-q;
      let sx=px,sy=py;
      if(g2>1e-9&&g2<1){const want=(f-.5)*LENS+.2+.5-f; // in rib units, from here
        const m=want/g2;let dx=gx*m,dy=gy*m;const l=Math.hypot(dx,dy),mx=34;if(l>mx){dx*=mx/l;dy*=mx/l}sx=px+dx*k;sy=py+dy*k}
      sx=Math.max(0,Math.min(W-1,Math.round(sx)));sy=Math.max(0,Math.min(H-1,Math.round(sy)));
      let so=(sy*W+sx)*4;if(src[so+3]<200)so=o;
      let r=src[so],gg=src[so+1],b=src[so+2];
      // edge between two ribs, one pixel wide
      const pw=Math.sqrt(g2)/k;let hi=at(SH,f),lo=at(SD,f);
      if(f<pw){const m=f/pw;hi*=m;lo=lo*m+SD[3][1]*(1-m)}
      const fine=Math.max(0,Math.min(1,(1/ (pw||1e-6)-3)/4));hi*=fine;lo*=fine; // ribs too thin to see fade out
      r=r+(shineC[0]-r)*hi;gg=gg+(shineC[1]-gg)*hi;b=b+(shineC[2]-b)*hi;
      r=r+(shadeC[0]-r)*lo;gg=gg+(shadeC[1]-gg)*lo;b=b+(shadeC[2]-b)*lo;
      D[o]=r;D[o+1]=gg;D[o+2]=b;D[o+3]=255}
    lx.putImageData(im,0,0);ctx.save();place(ctx);ctx.clip(L.p);ctx.setTransform(1,0,0,1,0,0);ctx.globalCompositeOperation='source-atop';ctx.drawImage(lay,0,0);ctx.restore()});
  place(ctx);
  // rims
  const st=ctx.createLinearGradient(-190,0,190,430);[[0,.95],[.3,.55],[.52,.12],[.8,.5],[1,.1]].forEach(([o,a])=>st.addColorStop(o,t.shine(a*t.sf)));
  const sh=ctx.createLinearGradient(-240,0,240,440);[[0,.2],[.34,.05],[.5,0],[.72,.05],[1,0]].forEach(([o,a])=>sh.addColorStop(o,t.shine(a*t.sf)));
  s.levels.forEach((L,i)=>{clip(ctx,L.p,()=>{ if(i<3){ctx.fillStyle=sh;ctx.fillRect(-300,-30,600,570)}
    ctx.strokeStyle=st;ctx.globalAlpha=.1;for(let n=1;n<6;n++){ctx.lineWidth=n*3;ctx.stroke(L.p)}
    ctx.globalAlpha=(L.tone??i)>2?.7:1;ctx.lineWidth=s.rim||4;ctx.stroke(L.p)});
    if(i&&!s.flat)clip(ctx,ring(s.levels[i-1].p,L.p),()=>strokes(ctx,L.p,6,4,t.glass(.2,.6,t.dark?.05:.03)),'evenodd')});
  s.over&&s.over(ctx,t);
  if(s.gem){const G=s.gem,p=gemPath(G.x,G.y,G.r);
    strokes(ctx,p,9,4.5,t.light(.86,.9,.07));
    ctx.fillStyle=vert(ctx,G.y-G.r*1.4,G.y+G.r*1.4,t.dark?[[0,t.light(.9,.8)],[1,t.light(.8,1)]]:[[0,t.light(.8,1.05)],[1,t.light(.95,.5)]]);ctx.fill(p);
    ctx.strokeStyle=t.shine(.8);ctx.lineWidth=2.5;clip(ctx,p,()=>ctx.stroke(p))}
}

/* ---- the five objects ---- */
const NUN="M56.50 8.57L56.91 8.45L57.11 8.08L57.46 4.81L57.37 4.49L57.12 4.28L54.76 4.07L51.98 4.00L49.21 4.08L46.45 4.33L43.44 4.77L40.72 5.34L37.78 6.15L35.16 7.05L32.33 8.22L29.83 9.43L27.39 10.80L25.04 12.31L23.00 13.79L21.26 15.20L19.37 16.89L17.77 18.47L16.07 20.35L14.63 22.10L12.02 25.82L10.71 28.02L9.65 30.04L7.83 34.25L6.99 36.70L6.35 38.91L5.42 43.45L4.95 48.07L4.94 52.45L5.34 56.83L6.16 61.16L6.78 63.44L7.50 65.68L9.18 69.79L11.26 73.74L13.72 77.47L16.54 80.95L19.69 84.14L23.14 87.01L26.87 89.52L30.83 91.65L34.98 93.38L39.28 94.68L43.39 95.50L47.85 95.95L52.32 95.94L56.76 95.50L61.11 94.62L65.35 93.33L69.42 91.63L73.28 89.56L76.92 87.14L80.28 84.39L83.36 81.34L86.10 78.04L88.69 74.29L90.71 70.54L92.45 66.39L93.76 62.11L94.63 57.75L95.06 53.36L95.11 51.16L95.04 48.70L94.58 44.37L93.65 39.87L92.26 35.51L91.36 33.28L90.34 31.11L89.07 28.77L87.67 26.51L86.45 24.77L86.00 24.58L85.69 24.70L76.18 32.13L76.01 32.34L76.03 32.83L77.54 35.39L78.73 38.06L79.59 40.66L80.15 43.17L80.50 45.88L80.57 48.62L80.38 51.36L79.89 54.23L79.16 56.86L78.14 59.53L76.90 62.01L75.36 64.45L73.74 66.62L71.77 68.74L69.61 70.66L67.13 72.45L64.64 73.89L62.02 75.10L59.30 76.05L56.33 76.78L53.47 77.19L50.40 77.35L47.49 77.22L44.42 76.81L41.38 76.10L38.56 75.17L35.82 73.98L33.17 72.53L30.64 70.83L28.40 69.00L26.17 66.83L24.25 64.57L22.74 62.47L21.48 60.40L20.28 58.05L19.33 55.77L18.53 53.40L17.92 50.96L17.48 48.45L17.22 45.90L17.16 43.31L17.28 40.90L17.60 38.28L18.08 35.88L18.80 33.29L19.63 30.94L20.65 28.64L21.83 26.40L23.18 24.24L24.70 22.16L26.37 20.18L28.19 18.32L30.16 16.58L32.26 14.99L34.49 13.54L36.62 12.36L39.05 11.23L41.35 10.36L43.94 9.58L46.36 9.04L48.82 8.66L51.30 8.45L53.80 8.42Z";
function book(L,lines,gem){const d=Math.PI/180;
  const leaf=([a,l,s1,s0,b])=>P(p=>{const c=Math.cos(a*d)*l,s=Math.sin(a*d)*l;for(const m of [1,-1]){p.moveTo(0,s1);p.bezierCurveTo(m*c*.22,s1-s*.1-b,m*c*.62,s1-s*.55-b,m*c,s1-s);
    const q=26;p.lineTo(m*c,s0-s+q);p.quadraticCurveTo(m*c,s0-s,m*(c-q*.9),s0-s-q*.12);p.bezierCurveTo(m*c*.62,s0-s*.55-b,m*c*.22,s0-s*.1-b,0,s0);p.closePath()}});
  return {levels:L.map(o=>({p:leaf(o),top:o[3]-90,bottom:o[2],tone:o[5]})),glow:{x:0,y:330,r:270,sx:.8},gem,rim:4,
    flute(_,i){const [a,l,s1,s0,b]=L[i],c=Math.cos(a*d)*l,s=Math.sin(a*d)*l,T=[],bz=(t,p1,p2,p3)=>3*(1-t)*(1-t)*t*p1+3*(1-t)*t*t*p2+t*t*t*p3;
      for(let j=0;j<=400;j++){const t=j/400;T.push([bz(t,c*.22,c*.62,c),bz(t,-s*.1-b,-s*.55-b,-s)])}
      const Y=x=>{x=Math.abs(x);let lo=0,hi=400;while(hi-lo>1){const m=(lo+hi)>>1;T[m][0]<x?lo=m:hi=m}const A=T[lo],B=T[hi];return A[1]+(B[1]-A[1])*(x-A[0])/(B[0]-A[0]||1)};
      return (x,y)=>(y-s0-Y(x))/(s1-s0)*lines+40}}}
const S={
 rosette(d){const known=d.known??3,part=d.part??4;
   const lob=(R,r,off)=>P(p=>{for(let i=0;i<30;i++){const a=(i*12+off-90)*Math.PI/180,h=6*Math.PI/180;
     const v=(rr,aa)=>[rr*Math.cos(aa),250+rr*Math.sin(aa)];
     if(!i)p.moveTo(...v(r,a-h));p.quadraticCurveTo(...v(R*.97,a-h*.95),...v(R,a));p.quadraticCurveTo(...v(R*.97,a+h*.95),...v(r,a+h))}p.closePath()});
   const petal=i=>P(p=>{const a=(i*12-90)*Math.PI/180,v=(r,w)=>[r*Math.cos(a)-w*Math.sin(a),250+r*Math.sin(a)+w*Math.cos(a)];
     p.moveTo(...v(196,0));p.bezierCurveTo(...v(204,-15),...v(226,-13),...v(241,0));p.bezierCurveTo(...v(226,13),...v(204,15),...v(196,0));p.closePath()});
   const R=[[241,212,0],[170,146,6],[104,88,0]];
   return {levels:R.map(([a,b,o],i)=>({p:lob(a,b,o),top:250-a,bottom:250+a,tone:[0,1,3][i]})),glow:{x:0,y:250,r:185},gem:{x:0,y:250,r:36},rib:14,rim:3,
     flute(L,i){const o=R[i][2],n=[90,60,30][i];
       return (x,y)=>{const A=Math.atan2(y-250,x)*180/Math.PI+90-o;
         return A/360*n+.5+400}},
     over(c,t){for(let i=0;i<known+part;i++){const p=petal(i),full=i<known;
       strokes(c,p,full?5:2,4,t.light(.84,1,.07));
       c.fillStyle=t.light(full?.86:.8,1,full?1:.38);c.fill(p);c.lineWidth=1.6;c.strokeStyle=t.light(.96,.5,full?.9:.5);c.stroke(p)}}}},
 nun(){const base=new Path2D(NUN),K=5.1,p=new Path2D();p.addPath(base,new DOMMatrix([K,0,0,K,-50*K,250-50*K]));
   return {levels:[{p,top:10,bottom:490,tone:2}],flat:true,glow:{x:-6,y:228,r:300,core:.6},gem:{x:-6,y:226,r:58},rim:4,
     flute(){return (px,py)=>{const x=px/K+50,y=(py-250)/K+50,ox=50,oy=50,or=46,ix=48.9,iy=45.6,ir=31.8,dx=ix-ox,dy=iy-oy,dr=ir-or,vx=x-ox,vy=y-oy;
       const a=dx*dx+dy*dy-dr*dr,b=-2*(vx*dx+vy*dy+or*dr),c=vx*vx+vy*vy-or*or,D=b*b-4*a*c;if(D<0)return NaN;
       const s1=(-b+Math.sqrt(D))/(2*a),s2=(-b-Math.sqrt(D))/(2*a);return (Math.abs(s1-.5)<Math.abs(s2-.5)?s1:s2)*5+20}}}},
 mushaf(){return book([[23,246,452,212,62,2]],7,{x:0,y:92,r:42})},
 voice(){const h=[170,310,430,310,170],w=74,g=16,cap=(x,v)=>P(p=>p.roundRect(x-w/2,250-v/2,w,v,w/2));
   return {levels:h.map((v,i)=>({p:cap((i-2)*(w+g),v),top:250-v/2,bottom:250+v/2,tone:[1,2,3,2,1][i],x:(i-2)*(w+g),v})),flat:true,glow:{x:0,y:250,r:250,core:.55},gem:{x:0,y:250,r:46},rim:3.5,
     flute(L){const H=L.v/2-w/2;return (x,y)=>{const Y=Math.max(0,Math.abs(y-250)-H);return 20+(w/2-Math.hypot(x-L.x,Y))/(w/2)*2.5}}}},
 books(d){const ready=d.ready??[0],H=[120,84,120,84,120,84],w=68,g=10,X=i=>-229+i*(w+g);
   const lv=H.map((y,i)=>({p:P(p=>p.roundRect(X(i),y,w,472-y,[22,22,9,9])),top:y,bottom:472,tone:[1,2,2,3,2,1][i],x:X(i)}));
   return {levels:lv,flat:true,rim:3.5,glows:ready.map(i=>({x:X(i)+w/2,y:320,r:330,sx:.9,core:.95,clip:lv[i].p})).concat([{x:X(ready[0]??0)+w/2,y:330,r:230,a:.55,core:.2}]),
     flute(L){return (x,y)=>{const v=Math.max(-1,Math.min(1,(x-L.x-w/2)/(w/2)));return (Math.asin(v*.96)/Math.asin(.96)+1)*2.5+20}},
     gem:{x:X(ready[0]??0)+w/2,y:52,r:27}}},
};
let grain;
window.ikhfaArt=function(canvas,name,o={}){
  const W=canvas.width,H=canvas.height,c=canvas.getContext('2d');c.clearRect(0,0,W,H);
  const t=tones(o);pane(c,W,H,S[name](o),t);
  if(!grain){grain=new OffscreenCanvas(128,128);const g=grain.getContext('2d'),d=g.createImageData(128,128);let r=7;for(let i=0;i<d.data.length;i+=4){r=(r*16807)%2147483647;const v=r&255;d.data[i]=d.data[i+1]=d.data[i+2]=v;d.data[i+3]=9}g.putImageData(d,0,0)}
  c.setTransform(1,0,0,1,0,0);c.globalCompositeOperation='source-atop';c.fillStyle=c.createPattern(grain,'repeat');c.fillRect(0,0,W,H);c.globalCompositeOperation='source-over';
};
})();
