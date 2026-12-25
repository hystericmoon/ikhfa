// Runs in the page. Paints page glow, art and glass panels (Adwam's lens, blur, tint, edge light) into one picture.
const S=2;
function lin(c){c/=255;return c<=.04045?c/12.92:((c+.055)/1.055)**2.4}
function cv(w,h){const c=document.createElement('canvas');c.width=w;c.height=h;return c}
const rgb=h=>[1,3,5].map(i=>parseInt(h.slice(i,i+2),16));
function sdf(x,y,w,h,r){const qx=Math.abs(x-w/2)-w/2+r,qy=Math.abs(y-h/2)-h/2+r,ax=Math.max(qx,0),ay=Math.max(qy,0);
 // squircle corner (n=3) like the app's shape
 const rd=r>=Math.min(w,h)/2-2;return (rd?Math.hypot(ax,ay):Math.pow(ax**2.5+ay**2.5,.4))+Math.min(Math.max(qx,qy),0)-r}
function panel(ctx,R,k,dark){const W=ctx.canvas.width,H=ctx.canvas.height;
 const x=Math.round(R.x*S),y=Math.round(R.y*S),w=Math.round(R.w*S),h=Math.round(R.h*S),r=Math.min(R.r*S,w/2,h/2),md=Math.min(w,h);
 if(x>=W||y>=H||x+w<=0||y+h<=0)return;
 if(k.sh){const s=cv(W,H),c=s.getContext('2d');c.filter=`blur(${k.sh*S}px)`;c.fillStyle=`rgba(${dark?'0,0,0':'20,28,80'},${dark?.36:.13})`;c.beginPath();c.roundRect(x,y+k.sh*S*.5,w,h,r);c.fill();c.filter='none';c.globalCompositeOperation='destination-out';c.fillStyle='#000';c.beginPath();c.roundRect(x+1,y+1,w-2,h-2,r);c.fill();ctx.drawImage(s,0,0)}
 const b=cv(W,H),bc=b.getContext('2d');bc.drawImage(ctx.canvas,0,0);if(k.blur){bc.filter=`blur(${k.blur*S}px)`;bc.drawImage(ctx.canvas,0,0);bc.filter='none'}
 const src=bc.getImageData(0,0,W,H).data,out=ctx.getImageData(0,0,W,H),o=out.data;
 const lh=Math.min(k.lh*S,md*.42),la=Math.min(k.la*S,md*.5),f=rgb(k.c),sat=k.sat||1,bev=Math.min(8*S,md*.3);
 const at=(px,py,c)=>{px=Math.max(0,Math.min(W-1.001,px));py=Math.max(0,Math.min(H-1.001,py));const i=px|0,j=py|0,u=px-i,v=py-j,q=(j*W+i)*4+c,j2=j+1<H?W*4:0,i2=i+1<W?4:0;return(src[q]*(1-u)+src[q+i2]*u)*(1-v)+(src[q+j2]*(1-u)+src[q+j2+i2]*u)*v};
 for(let j=Math.max(0,-y);j<h&&y+j<H;j++)for(let i=Math.max(0,-x);i<w&&x+i<W;i++){const px=i+.5,py=j+.5,d=sdf(px,py,w,h,r);if(d>.75)continue;
  const m=Math.min(1,Math.max(0,.5-d/1.5));let gx=0,gy=0;if(-d<Math.max(lh,bev)+2){gx=sdf(px+1,py,w,h,r)-d;gy=sdf(px,py+1,w,h,r)-d;const l=Math.hypot(gx,gy)||1;gx/=l;gy/=l}
  let D=0;if(-d<lh){const t=1-Math.max(0,-d)/lh;D=(1-Math.sqrt(1-t*t))*la}
  const X=x+i,Y=y+j,c=[at(X-gx*D*1.12,Y-gy*D*1.12,0),at(X-gx*D,Y-gy*D,1),at(X-gx*D*.88,Y-gy*D*.88,2)];
  const L=c[0]*.2126+c[1]*.7152+c[2]*.0722;
  const up=Math.max(0,-gy),dn=Math.max(0,gy),lf=Math.max(0,-gx),rt=Math.max(0,gx);
  // edge light: a thin bright rim (top strongest, a little at the bottom), a soft inner glow
  const e=Math.max(0,1-Math.abs(-d-1.4)/1.6),ig=-d<bev?(1-(-d)/bev)**2:0;
  const rim=e*(up*.95+lf*.55+dn*.6+rt*.35)*(dark?.42:1)*k.rim+ig*(up*.35+lf*.22+dn*.3+rt*.18)*(dark?.22:.8)*k.rim;
  const sh=(-d<bev*.24?1:0)*0;
  const p=((Y)*W+X)*4;for(let n=0;n<3;n++){let v=L+(c[n]-L)*sat;v=v*(1-k.a)+f[n]*k.a;v=v+(255-v)*Math.min(1,rim);if(lf>.3&&n==2)v+=e*lf*10*(dark?.6:1);o[p+n]=o[p+n]*(1-m)+Math.max(0,Math.min(255,v))*m}}
 ctx.putImageData(out,0,0)}
async function bake(K,dark,base,glow,under){const root=document.querySelector('[data-root]'),RR=root.getBoundingClientRect(),W=RR.width,H=RR.height;
 const c=cv(W*S,H*S),x=c.getContext('2d',{willReadFrequently:true});
 if(under){const im=new Image();im.src=under;await im.decode();x.drawImage(im,0,0,W*S,H*S)}
 else{x.fillStyle=base;x.fillRect(0,0,W*S,H*S);const g=rgb(glow);for(const [cx,cy,hw,hh,a] of [[.3*W,0,.95*W,.5*H,dark?.34:.24],[.75*W,H,.8*W,.3*H,dark?.22:.17]]){x.save();x.translate(cx*S,cy*S);x.scale(1,hh/hw);const q=x.createRadialGradient(0,0,0,0,0,hw*S);for(let i=0;i<=8;i++){const t=i/8;q.addColorStop(t,`rgba(${g},${a*(1-t)**1.6})`)}x.fillStyle=q;x.fillRect(-2*W*S,-3*H*S,4*W*S,6*H*S);x.restore()}}
 for(const el of root.querySelectorAll('[data-g],[data-art]')){const fl=!!el.closest('[data-float]');if(fl!=!!under)continue;const q=el.getBoundingClientRect(),R={x:q.x-RR.x,y:q.y-RR.y,w:q.width,h:q.height};
  if(el.dataset.art!=null){const im=el;await im.decode();x.save();const cl=el.closest('[data-clip]');if(cl){const z=cl.getBoundingClientRect();x.beginPath();x.roundRect((z.x-RR.x+1)*S,(z.y-RR.y+1)*S,(z.width-2)*S,(z.height-2)*S,parseFloat(getComputedStyle(cl).borderRadius)*S);x.clip()}x.imageSmoothingQuality='high';x.globalAlpha=+(el.dataset.art||1);const fw=Math.round(R.w*S),fh=Math.round(R.h*S),q2=cv(fw,fh),z2=q2.getContext('2d');z2.imageSmoothingQuality='high';z2.drawImage(im,0,0,fw,fh);const fd=+(el.dataset.fade||0);if(fd){z2.globalCompositeOperation='destination-out';const lg=z2.createLinearGradient(0,fh*(1-fd),0,fh);lg.addColorStop(0,'rgba(0,0,0,0)');lg.addColorStop(1,'#000');z2.fillStyle=lg;z2.fillRect(0,fh*(1-fd),fw,fh)}x.drawImage(q2,R.x*S,R.y*S);x.restore()}
  else{R.r=parseFloat(getComputedStyle(el).borderTopLeftRadius)||0;if(el.dataset.sweep==null)panel(x,R,K[el.dataset.g],dark)}}
 // worst contrast of every text run against what is really behind it
 const D=x.getImageData(0,0,W*S,H*S).data,res=[],tw=document.createTreeWalker(root,NodeFilter.SHOW_TEXT);let n;const Lm=(a,b,c)=>.2126*lin(a)+.7152*lin(b)+.0722*lin(c);
 while(n=tw.nextNode()){if(!n.data.trim())continue;const pe=n.parentElement,fl=!!pe.closest('[data-float]');if(fl!=!!under)continue;const rg=document.createRange();rg.selectNodeContents(n);const st=getComputedStyle(pe),m=st.color.match(/[\d.]+/g).map(Number),lt=Lm(...m);const gem=pe.closest('[data-solid]');if(gem)continue;const cs=[];for(const q of rg.getClientRects())for(let yy=q.y-RR.y;yy<q.bottom-RR.y;yy+=1.5)for(let xx=q.x-RR.x;xx<q.right-RR.x;xx+=1.5){if(xx<0||yy<0||xx>=W||yy>=H)continue;const i=((yy*S|0)*W*S+(xx*S|0))*4,l=Lm(D[i],D[i+1],D[i+2]);cs.push((Math.max(l,lt)+.05)/(Math.min(l,lt)+.05))}if(cs.length<20)continue;cs.sort((a,b)=>a-b);res.push([+cs[cs.length*.01|0].toFixed(2),parseFloat(st.fontSize),n.data.slice(0,28)])}
 res.sort((a,b)=>a[0]-b[0]);
 const floats=under?[...root.querySelectorAll('[data-float]')].map(f=>{const q=f.getBoundingClientRect(),p=14,a=cv((q.width+2*p)*S,(q.height+2*p)*S);a.getContext('2d').drawImage(c,-(q.x-RR.x-p)*S,-(q.y-RR.y-p)*S);return a.toDataURL('image/png')}):[];
 return{png:c.toDataURL('image/png'),res:res.slice(0,5),floats}}
