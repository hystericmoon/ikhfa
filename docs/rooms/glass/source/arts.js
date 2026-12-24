const {chromium}=require('playwright'),fs=require('fs');(async()=>{const b=await chromium.launch(),p=await b.newPage();await p.goto('file://'+__dirname+'/arts.html');
const L=[['nun-on','nun',{on:1}],['nun','nun',{}],['nun-dark','nun',{dark:1}]];for(const n of ['mushaf','rosette','voice','books'])L.push([n,n,{}],[n+'-dark',n,{dark:1}]);
for(const [k,h,c] of [['green',158,.1],['maroon',15,.11],['grey',274,.006]])for(const n of ['nun','mushaf','rosette','books'])L.push([n+'-'+k,n,{hue:h,chroma:c}]);
for(const [f,n,o] of L){const u=await p.evaluate(([n,o,s])=>go(n,o,s),[n,o,/-(green|maroon|grey)/.test(f)?420:1100]);fs.writeFileSync(__dirname+'/img/'+f+'.png',Buffer.from(u.split(',')[1],'base64'))}
await b.close()})()
