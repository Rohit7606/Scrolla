// Run with Node 24 and sharp 0.35.6. Arial is used for the approved tagline.
const sh = require('sharp')
const root = require('node:path').resolve(__dirname, '..') + '/'
const d = root + 'docs/assets/'
const svg = (w, h, body, scale = 1) => Buffer.from(
  `<svg xmlns="http://www.w3.org/2000/svg" width="${w*scale}" height="${h*scale}" viewBox="0 0 ${w} ${h}">${body}</svg>`
)

async function phone(name, x, y, angle, w) {
  const scale = 4
  const frame = svg(470, 950, `
    <defs><linearGradient id="r" x2="100%" y2="60%">
      <stop stop-color="#fff1eb"/><stop offset=".1" stop-color="#85645e"/>
      <stop offset=".25" stop-color="#282022"/><stop offset=".56" stop-color="#a8857b"/>
      <stop offset="1" stop-color="#251819"/>
    </linearGradient></defs>
    <rect x="1" y="1" width="468" height="948" rx="62" fill="url(#r)"/>
    <rect x="5" y="5" width="460" height="940" rx="58" fill="#080708"/>`, scale)

  // All three concentric arcs share a centre 63 units from either edge.
  // Extend the first and last background scanlines before clipping once.
  const flat = await sh(d + name + '-full.webp').resize(440*scale, 896*scale)
    .extend({top:22*scale, bottom:2*scale, left:0, right:0, extendWith:'copy'})
    .png().toBuffer()
  const screen = await sh(flat).ensureAlpha().composite([{
    input:svg(440,920,'<rect width="440" height="920" rx="48"/>',scale),
    blend:'dest-in'
  }]).png().toBuffer()
  const camera = svg(20,20,`
    <circle cx="10" cy="10" r="9" fill="#060607"/>
    <circle cx="10" cy="10" r="4" fill="#171922"/>`, scale)
  const device = await sh(frame).composite([
    {input:screen,left:15*scale,top:15*scale},
    {input:camera,left:225*scale,top:24*scale}
  ]).png().toBuffer()
  const rotated = await sh(device).rotate(angle,{background:'#0000'}).png().toBuffer()
  const {width} = await sh(rotated).metadata()
  const a = await sh(rotated).resize(Math.round(width*w/(470*scale)),null,{
    kernel:'lanczos3'
  }).png().toBuffer()
  const m=await sh(a).metadata(),left=x-Math.round(m.width/2),top=y
const b=await sh(a).extend({top:85,bottom:85,left:85,right:85,background:'#0000'}).linear([0,0,0,0.72],[0,0,0,0]).blur(29).png().toBuffer()
  return [{input:b,left:left-98,top:top-60},{input:a,left,top}]}
async function render(alt) {
let seed=16217; const random=()=>{seed^=seed<<13;seed^=seed>>>17;seed^=seed<<5;return (seed>>>0)/4294967296}
const bg = Buffer.alloc(1800*675*3)
const g = (x,y,a,b,c,d)=>Math.exp(-(((x-a)/c)**2+((y-b)/d)**2))
for(let y=0;y<675;y++) for(let x=0;x<1800;x++){
    const v=g(x,y,alt?900:740,alt?200:330,920,550)
    const h=alt?g(x,y,905,490,520,260):g(x,y,965,315,390,370)
    const q=alt?g(x,y,990,40,290,235):g(x,y,485,205,310,190)
    const noise=(random()-.5)*4;
    [10+67*v+162*h+76*q,5+11*v+55*h+28*q,10+16*v+25*h+21*q].forEach((z,i)=>bg[(1800*y+x)*3+i]=Math.min(255,z+noise))}
const layers = alt
    ? [...await phone('home',181,100,-9,404),...await phone('insights',1625,102,9,404)]
    : [...await phone('insights',1440,110,7,430),...await phone('home',1120,54,-5,444)]
let w=alt?710:680,x=alt?545:118
let mark=await sh(root+'app/src/main/res/drawable/scrolla_wordmark.png').trim().resize(w).png().toBuffer()
layers.push({input:mark,left:x,top:alt?190:199},{input:svg(820,90,'<text x="410" y="60" fill="#fff4ee" text-anchor="middle" font-family="Arial" font-size="46">How far did you scroll today?</text>'),left:x+w/2-410,top:alt?407:404})
let out=await sh(bg,{raw:{width:1800,height:675,channels:3}}).extend({top:200,bottom:800,left:300,right:300,background:'#000'}).png().toBuffer()
out=await sh(out).composite(layers.map(l=>({...l,left:l.left+300,top:l.top+200}))).png().toBuffer()
let file=d+(alt?'banner-b.webp':'banner-a.webp')
const rendered = await sh(out).extract({left:300,top:200,width:1800,height:675}).webp({quality:95}).toBuffer()
const fs = require('node:fs')
if (!fs.existsSync(file) || !fs.readFileSync(file).equals(rendered)) {
  fs.writeFileSync(file, rendered)
}
}

render(false).then(() => render(true)).catch(error => {
  console.error(error)
  process.exitCode = 1
})
