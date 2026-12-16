import AppKit
let a=CommandLine.arguments, root=a[1]
func load(_ p:String)->CGImage { NSBitmapImageRep(data:try! Data(contentsOf:URL(fileURLWithPath:p)))!.cgImage! }
let cs=CGColorSpace(name:CGColorSpace.sRGB)!
func ctx(_ w:Int,_ h:Int)->CGContext{ let c=CGContext(data:nil,width:w,height:h,bitsPerComponent:8,bytesPerRow:w*4,space:cs,bitmapInfo:CGImageAlphaInfo.premultipliedLast.rawValue)!; c.interpolationQuality = .high; return c }
func save(_ i:CGImage,_ p:String){ try! NSBitmapImageRep(cgImage:i).representation(using:.png,properties:[:])!.write(to:URL(fileURLWithPath:root+"/"+p)) }
let img=load(root+"/branding/logo-original.png"), w=img.width,h=img.height
let c=ctx(w,h); c.setFillColor(CGColor(red:1,green:1,blue:1,alpha:1)); c.fill(CGRect(x:0,y:0,width:w,height:h)); c.draw(img,in:CGRect(x:0,y:0,width:w,height:h))
let p=c.data!.bindMemory(to:UInt8.self,capacity:w*h*4)
func mn(_ i:Int)->Int{ min(Int(p[i*4]),Int(p[i*4+1]),Int(p[i*4+2])) }
func mx(_ i:Int)->Int{ max(Int(p[i*4]),Int(p[i*4+1]),Int(p[i*4+2])) }
// Everything light that is connected to the border is background.
var bg=[Bool](repeating:false,count:w*h), st=[Int]()
for x in 0..<w { st += [x,(h-1)*w+x] }; for y in 0..<h { st += [y*w,y*w+w-1] }
while let i=st.popLast(){ if bg[i]||mn(i)<215 {continue}; bg[i]=true; let x=i%w,y=i/w
  if x>0{st.append(i-1)}; if x<w-1{st.append(i+1)}; if y>0{st.append(i-w)}; if y<h-1{st.append(i+w)} }
// The rim blends from white into the dark outline: turn that blend into transparency.
var dist=[UInt8](repeating:255,count:w*h), q=[Int]()
for i in 0..<w*h where bg[i] { dist[i]=0; q.append(i) }
var k=0; while k<q.count { let i=q[k]; k+=1; if dist[i]>=6 {continue}; let x=i%w,y=i/w
  for j in [x>0 ? i-1:i, x<w-1 ? i+1:i, y>0 ? i-w:i, y<h-1 ? i+w:i] where dist[j]==255 { dist[j]=dist[i]+1; q.append(j) } }
for i in 0..<w*h { if bg[i] { for n in 0..<4 {p[i*4+n]=0} } else if dist[i]<=6 && mx(i)>60 {
  let l=(Int(p[i*4])+Int(p[i*4+1])+Int(p[i*4+2]))/3; let al=max(0,min(255,(255-l)*255/225))
  p[i*4]=UInt8(12*al/255);p[i*4+1]=UInt8(10*al/255);p[i*4+2]=UInt8(40*al/255);p[i*4+3]=UInt8(al) } }
let cut=c.makeImage()!
var x0=w,x1=0,y0=h,y1=0
for y in 0..<h { for x in 0..<w where p[(y*w+x)*4+3]>40 { x0=min(x0,x);x1=max(x1,x);y0=min(y0,y);y1=max(y1,y) } }
let logo=cut.cropping(to:CGRect(x:x0,y:y0,width:x1-x0+1,height:y1-y0+1))!
func place(_ i:CGImage,_ size:Int,_ height:Double,_ bgd:((CGContext)->Void)?=nil)->CGImage { let o=ctx(size,size); bgd?(o)
  let hh=Double(size)*height, ww=hh*Double(i.width)/Double(i.height); o.draw(i,in:CGRect(x:(Double(size)-ww)/2,y:(Double(size)-hh)/2,width:ww,height:hh)); return o.makeImage()! }
save(place(logo,1024,0.98),"branding/logo.png")
save(place(logo,480,0.98),"app/src/main/res/drawable-nodpi/logo.png")
save(place(logo,432,0.58),"app/src/main/res/mipmap-xxxhdpi/ic_launcher_foreground.png")
// Monochrome: only the dark lines, which the launcher tints.
let m=ctx(logo.width,logo.height); m.draw(logo,in:CGRect(x:0,y:0,width:logo.width,height:logo.height))
let d=m.data!.bindMemory(to:UInt8.self,capacity:logo.width*logo.height*4)
for i in 0..<logo.width*logo.height { let l=(Int(d[i*4])+Int(d[i*4+1])+Int(d[i*4+2]))/3; let v=Int(d[i*4+3])*max(0,min(255,(110-l)*5))/255; for n in 0..<3 {d[i*4+n]=0}; d[i*4+3]=UInt8(v) }
save(place(m.makeImage()!,432,0.58),"app/src/main/res/mipmap-xxxhdpi/ic_launcher_monochrome.png")
let grad:(CGContext)->Void={ o in let s=Double(o.width); let g=CGGradient(colorsSpace:cs,colors:[CGColor(red:0.91,green:0.99,blue:0.97,alpha:1),CGColor(red:0.50,green:0.87,blue:0.83,alpha:1)] as CFArray,locations:[0,1])!
  o.addPath(CGPath(roundedRect:CGRect(x:0,y:0,width:s,height:s),cornerWidth:s*0.22,cornerHeight:s*0.22,transform:nil)); o.clip(); o.drawLinearGradient(g,start:CGPoint(x:0,y:s),end:CGPoint(x:s,y:0),options:[]) }
save(place(logo,192,0.86,grad),"website/icon.png"); save(place(logo,512,0.98),"website/logo.png")
// Contact sheet to look at.
let t=ctx(1000,500); t.setFillColor(CGColor(red:0.08,green:0.07,blue:0.13,alpha:1)); t.fill(CGRect(x:0,y:0,width:500,height:500)); t.setFillColor(CGColor(red:1,green:1,blue:1,alpha:1)); t.fill(CGRect(x:500,y:0,width:500,height:500))
t.draw(place(logo,480,0.98),in:CGRect(x:10,y:10,width:480,height:480)); t.draw(place(logo,192,0.86,grad),in:CGRect(x:520,y:250,width:200,height:200)); t.draw(place(m.makeImage()!,432,0.9),in:CGRect(x:740,y:200,width:250,height:250))
try! NSBitmapImageRep(cgImage:t.makeImage()!).representation(using:.png,properties:[:])!.write(to:URL(fileURLWithPath:a[2]))
