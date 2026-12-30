const crypto=require("crypto");
const attempts=new Map();
function safeEqual(a,b){const x=Buffer.from(String(a||"")),y=Buffer.from(String(b||""));return x.length===y.length&&crypto.timingSafeEqual(x,y);}
module.exports=async function(req,res){
 res.setHeader("Cache-Control","no-store");
 if(req.method!=="POST"){res.setHeader("Allow","POST");return res.status(405).json({error:"Method not allowed"});}
 const ip=(req.headers["x-forwarded-for"]||"unknown").toString().split(",")[0].trim(),now=Date.now();
 const e=attempts.get(ip)||{count:0,start:now};if(now-e.start>900000){e.count=0;e.start=now;}e.count++;attempts.set(ip,e);
 if(e.count>5)return res.status(429).json({error:"Too many pairing attempts. Try later."});
 let body=req.body;if(typeof body==="string"){try{body=JSON.parse(body);}catch(_){return res.status(400).json({error:"Invalid JSON"});}}
 const pairing=process.env.DEVICE_PAIRING_CODE,signing=process.env.APP_ACCESS_TOKEN;if(!pairing||!signing||!safeEqual(body&&body.pairingCode,pairing))return res.status(401).json({error:"Invalid pairing code"});
 const issued=Math.floor(now/1000),head=Buffer.from(JSON.stringify({alg:"HS256",typ:"JWT"})).toString("base64url"),payload=Buffer.from(JSON.stringify({sub:"erocore-android-device",iat:issued,exp:issued+2592000})).toString("base64url"),data=head+"."+payload;
 const sig=crypto.createHmac("sha256",signing).update(data).digest("base64url");
 return res.status(200).json({token:data+"."+sig,expiresIn:2592000});
};