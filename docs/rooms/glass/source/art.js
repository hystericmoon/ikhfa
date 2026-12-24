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

/** spec: levels [{p,top,bottom,tone}], glow {x,y,r,sx}, gem {x,y,r}, lit [paths], rib, fade, extra(x,t) */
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
  // ribs
  const rib=(s.rib||15)*k,n=Math.ceil(W/rib/2)+1;
  ctx.save();place(ctx);ctx.clip(clipAll);ctx.setTransform(1,0,0,1,0,0);
  for(let q=-n-1;q<=n;q++){const X=tx+q*rib+(s.ribOff||0)*k;
    ctx.save();ctx.beginPath();ctx.rect(X,0,rib+.6,H);ctx.clip();
    const from=X+rib/2-rib*LENS/2+rib*.2;ctx.setTransform(1/LENS,0,0,1,X-from/LENS,0);
    ctx.globalCompositeOperation='source-atop';ctx.drawImage(soft,0,0);ctx.restore();
    const g=ctx.createLinearGradient(X,0,X+rib,0);
    [[0,t.shine(t.dark?.2:.5)],[.16,t.shine(.1*t.sf)],[.55,t.shine(0)],[.86,t.glass(.22,.7,t.dark?.2:.09)],[1,t.glass(.22,.7,t.dark?.34:.2)]].forEach(a=>g.addColorStop(...a));
    ctx.fillStyle=g;ctx.fillRect(X,0,rib+.6,H)}
  ctx.restore();place(ctx);
  s.under&&s.under(ctx,t);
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
  if(s.fade){ctx.setTransform(1,0,0,1,0,0);ctx.globalCompositeOperation='destination-in';
    const F=s.fade===true?.45:s.fade;ctx.fillStyle=vert(ctx,H-508*k*F,H,[[0,'#000'],[.35,'rgba(0,0,0,.86)'],[.65,'rgba(0,0,0,.48)'],[.88,'rgba(0,0,0,.1)'],[1,'rgba(0,0,0,0)']]);ctx.fillRect(0,0,W,H);ctx.globalCompositeOperation='source-over'}
}

/* ---- the five objects ---- */
const NUN="M56.50 8.57L56.91 8.45L57.11 8.08L57.46 4.81L57.37 4.49L57.12 4.28L54.76 4.07L51.98 4.00L49.21 4.08L46.45 4.33L43.44 4.77L40.72 5.34L37.78 6.15L35.16 7.05L32.33 8.22L29.83 9.43L27.39 10.80L25.04 12.31L23.00 13.79L21.26 15.20L19.37 16.89L17.77 18.47L16.07 20.35L14.63 22.10L12.02 25.82L10.71 28.02L9.65 30.04L7.83 34.25L6.99 36.70L6.35 38.91L5.42 43.45L4.95 48.07L4.94 52.45L5.34 56.83L6.16 61.16L6.78 63.44L7.50 65.68L9.18 69.79L11.26 73.74L13.72 77.47L16.54 80.95L19.69 84.14L23.14 87.01L26.87 89.52L30.83 91.65L34.98 93.38L39.28 94.68L43.39 95.50L47.85 95.95L52.32 95.94L56.76 95.50L61.11 94.62L65.35 93.33L69.42 91.63L73.28 89.56L76.92 87.14L80.28 84.39L83.36 81.34L86.10 78.04L88.69 74.29L90.71 70.54L92.45 66.39L93.76 62.11L94.63 57.75L95.06 53.36L95.11 51.16L95.04 48.70L94.58 44.37L93.65 39.87L92.26 35.51L91.36 33.28L90.34 31.11L89.07 28.77L87.67 26.51L86.45 24.77L86.00 24.58L85.69 24.70L76.18 32.13L76.01 32.34L76.03 32.83L77.54 35.39L78.73 38.06L79.59 40.66L80.15 43.17L80.50 45.88L80.57 48.62L80.38 51.36L79.89 54.23L79.16 56.86L78.14 59.53L76.90 62.01L75.36 64.45L73.74 66.62L71.77 68.74L69.61 70.66L67.13 72.45L64.64 73.89L62.02 75.10L59.30 76.05L56.33 76.78L53.47 77.19L50.40 77.35L47.49 77.22L44.42 76.81L41.38 76.10L38.56 75.17L35.82 73.98L33.17 72.53L30.64 70.83L28.40 69.00L26.17 66.83L24.25 64.57L22.74 62.47L21.48 60.40L20.28 58.05L19.33 55.77L18.53 53.40L17.92 50.96L17.48 48.45L17.22 45.90L17.16 43.31L17.28 40.90L17.60 38.28L18.08 35.88L18.80 33.29L19.63 30.94L20.65 28.64L21.83 26.40L23.18 24.24L24.70 22.16L26.37 20.18L28.19 18.32L30.16 16.58L32.26 14.99L34.49 13.54L36.62 12.36L39.05 11.23L41.35 10.36L43.94 9.58L46.36 9.04L48.82 8.66L51.30 8.45L53.80 8.42Z";
const circle=(x,y,r)=>P(p=>p.arc(x,y,r,0,TAU));
/* a crescent between two circles, open towards the upper right like the logo */
function crescent(r,ir,dx,dy){return P(p=>{const a0=-1.42,a1=-.6;p.arc(0,250,r,a1,a0+TAU);const ix=dx,iy=250+dy;
  p.arc(ix,iy,ir,a0+TAU+.03,a1-.0,true);p.closePath()})}
const S={
 nun(){ // the logo's own nun, three times, one inside the other
   const base=new Path2D(NUN),at=(k,x,y)=>{const p=new Path2D();p.addPath(base,new DOMMatrix([k,0,0,k,x-50*k,y-50*k]));return p};
   const lv=[[5.25,0,250,1],[3.42,-6,222,2],[2.12,-10,204,4]];
   return {levels:lv.map(([k,x,y,tone])=>({p:at(k,x,y),top:y-46*k,bottom:y+46*k,tone})),flat:true,glow:{x:-12,y:196,r:300,core:.5},gem:{x:-13,y:192,r:33},rib:15}},
 mushaf(){
   const leaf=(th,L,s0,s1,b)=>P(p=>{const c=Math.cos(th)*L,s=Math.sin(th)*L;
     for(const m of [1,-1]){p.moveTo(0,s1);
       p.bezierCurveTo(m*c*.22,s1-s*.1-b,m*c*.62,s1-s*.55-b,m*c,s1-s);
       const q=14;p.lineTo(m*c,s0-s+q);p.quadraticCurveTo(m*c,s0-s,m*(c-q*.8),s0-s-q*.15);
       p.bezierCurveTo(m*c*.62,s0-s*.55-b,m*c*.22,s0-s*.1-b,0,s0);p.closePath()}});
   const d=Math.PI/180;
   const L=[[4,240,458,250,46],[19,240,450,250,46],[34,236,442,250,42],[49,230,434,250,34],[64,220,426,250,22]];
   return {levels:L.map(([a,l,s0,s1,b],i)=>({p:leaf(a*d,l,s0,s1,b),top:60+i*0,bottom:452,tone:i})),glow:{x:0,y:330,r:250,sx:.62},gem:{x:0,y:60,r:27},rib:15,
     over(c,t){const g=c.createRadialGradient(0,330,0,0,330,120);g.addColorStop(0,t.light(.97,.45,.95));g.addColorStop(.5,t.light(.88,.9,.5));g.addColorStop(1,t.light(.8,1,0));
       c.save();c.scale(.2,1);c.fillStyle=g;c.fillRect(-130,200,260,260);c.restore()}}},
 rosette(d){const known=d.known??3,part=d.part??4;
   const lob=(R,r,off)=>P(p=>{for(let i=0;i<30;i++){const a=(i*12+off-90)*Math.PI/180,h=6*Math.PI/180;
     const v=(rr,aa)=>[rr*Math.cos(aa),250+rr*Math.sin(aa)];
     if(!i)p.moveTo(...v(r,a-h));p.quadraticCurveTo(...v(R*.97,a-h*.95),...v(R,a));p.quadraticCurveTo(...v(R*.97,a+h*.95),...v(r,a+h))}p.closePath()});
   const petal=i=>P(p=>{const a=(i*12-90)*Math.PI/180,v=(r,w)=>[r*Math.cos(a)-w*Math.sin(a),250+r*Math.sin(a)+w*Math.cos(a)];
     p.moveTo(...v(196,0));p.bezierCurveTo(...v(204,-15),...v(226,-13),...v(241,0));p.bezierCurveTo(...v(226,13),...v(204,15),...v(196,0));p.closePath()});
   const R=[[241,214,0],[196,172,6],[152,133,0],[112,97,6],[78,67,0]];
   return {levels:R.map(([a,b,o])=>({p:lob(a,b,o),top:250-a,bottom:250+a})),glow:{x:0,y:250,r:170},gem:{x:0,y:250,r:30},rib:14,rim:3,
     over(c,t){for(let i=0;i<known+part;i++){const p=petal(i),full=i<known;
       strokes(c,p,full?5:2,4,t.light(.84,1,.07));
       c.fillStyle=t.light(full?.86:.8,1,full?1:.38);c.fill(p);c.lineWidth=1.6;c.strokeStyle=t.light(.96,.5,full?.9:.5);c.stroke(p)}}}},
 voice(){
   const h=[190,300,236,400,268,330,150],w=24,g=5,levels=[];
   const cap=(x,h)=>P(p=>p.roundRect(x-w/2,250-h/2,w,h,w/2));
   const tone=i=>[4,3,3,2,2,1,0][i];
   const xs=[];h.forEach((v,i)=>xs.push([51+i*(w+g),v*(i==6?.8:1),i]));
   for(let i=6;i>=0;i--)for(const m of [-1,1]){const [x,v]=xs[i];levels.push({p:cap(m*x,v),top:250-v/2,bottom:250+v/2,tone:tone(i)})}
   return {levels,flat:true,glow:{x:0,y:250,r:230,sy:1.3,core:.56},gem:{x:0,y:250,r:33},rib:9,ribOff:0,rim:2.5}},
 books(d){const ready=d.ready??[0];
   const B=[[-228,72,96],[-153,64,58],[-86,84,120],[1,60,40],[64,78,84],[145,68,132]];
   const T=[1,3,2,4,2,1];
   const path=([x,w,y])=>P(p=>p.roundRect(x,y,w,520-y,[13,13,0,0]));
   return {levels:B.map((b,i)=>({p:path(b),top:b[2],bottom:500,tone:T[i]})),flat:true,fade:.3,rib:12,rim:3,
     glows:ready.map(i=>({x:B[i][0]+B[i][1]/2,y:300,r:235,sx:.62,clip:undefined,a:1})),
     over(c,t){B.forEach((b,i)=>{const on=ready.includes(i),[x,w,y]=b;
       if(on)clip(c,path(b),()=>{const g=vert(c,y,500,[[0,t.light(.8,1,.25)],[.35,t.light(.86,1,.8)],[.75,t.light(.95,.6,.95)],[1,t.light(.97,.4,.9)]]);c.fillStyle=g;c.fillRect(x+13,y+14,w-26,520)});
       for(const yy of [y+44,y+56,y+206,y+218]){c.fillStyle=on?t.light(.99,.2,.9):t.light(.8,1,.85);c.fillRect(x+3,yy,w-6,3.4)}})},
     gem:{x:ready.length?B[ready[0]][0]+36:0,y:46,r:25}}},
};
let grain;
window.ikhfaArt=function(canvas,name,o={}){
  const W=canvas.width,H=canvas.height,c=canvas.getContext('2d');c.clearRect(0,0,W,H);
  const t=tones(o);pane(c,W,H,S[name](o),t);
  if(!grain){grain=new OffscreenCanvas(128,128);const g=grain.getContext('2d'),d=g.createImageData(128,128);let r=7;for(let i=0;i<d.data.length;i+=4){r=(r*16807)%2147483647;const v=r&255;d.data[i]=d.data[i+1]=d.data[i+2]=v;d.data[i+3]=9}g.putImageData(d,0,0)}
  c.setTransform(1,0,0,1,0,0);c.globalCompositeOperation='source-atop';c.fillStyle=c.createPattern(grain,'repeat');c.fillRect(0,0,W,H);c.globalCompositeOperation='source-over';
};
})();
