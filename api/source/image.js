const HOSTS=["animenewsnetwork.com","crunchyroll.com","animecorner.me","myanimelist.net","mangamogura.com","animeherald.com"];

function safePage(value,base) {
  try {
    const u=new URL(value,base), host=u.hostname.toLowerCase().replace(/\.$/,"");
    if(!["http:","https:"].includes(u.protocol)||u.username||u.password||
      !HOSTS.some(x=>host===x||host.endsWith("."+x))) return null;
    u.hash="";
    return u;
  } catch { return null; }
}

function safeImage(value,base) {
  try {
    const u=new URL(value,base), host=u.hostname.toLowerCase().replace(/\.$/,"");
    if(!["http:","https:"].includes(u.protocol)||u.username||u.password||
      !host||host==="localhost"||host.endsWith(".localhost")||host.endsWith(".local")||
      host.endsWith(".internal")||/^\d{1,3}(?:\.\d{1,3}){3}$/.test(host)||
      host==="[::1]"||host.startsWith("127.")||host.startsWith("10.")||
      host.startsWith("192.168.")||host.startsWith("169.254.")) return null;
    u.hash="";
    return u;
  } catch { return null; }
}

const decode=s=>s.replace(/&amp;/gi,"&").replace(/&quot;/gi,'"')
  .replace(/&#39;|&apos;/gi,"'").replace(/&lt;/gi,"<").replace(/&gt;/gi,">");

const attrs=s=>{
  const out={};
  for(const m of s.matchAll(/([\w:-]+)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))/g))
    out[m[1].toLowerCase()]=decode(m[2]??m[3]??m[4]??"");
  return out;
};

function srcsetCandidates(value) {
  return String(value||"").split(",").map(part=>part.trim().split(/\s+/)[0]).filter(Boolean);
}

module.exports=async function(req,res) {
  res.setHeader("Cache-Control","public, s-maxage=86400, stale-while-revalidate=604800");
  res.setHeader("Access-Control-Allow-Origin","*");
  res.setHeader("Access-Control-Allow-Methods","GET, OPTIONS");
  if(req.method==="OPTIONS") return res.status(204).json({});
  if(req.method!=="GET") return res.status(405).json({error:"Method not allowed"});

  const raw=req.query?.url;
  const initial=safePage(Array.isArray(raw)?raw[0]:raw||"");
  if(!initial||String(raw).length>2048) return res.status(400).json({image:null});

  try {
    let current=initial,response;
    for(let i=0;i<=3;i++) {
      response=await fetch(current,{redirect:"manual",signal:AbortSignal.timeout(6500),headers:{
        Accept:"text/html,application/xhtml+xml;q=0.9",
        "User-Agent":"Mozilla/5.0 (compatible; Otaku360ImageBot/2.0)"
      }});
      if(![301,302,303,307,308].includes(response.status)) break;
      const location=response.headers.get("location");
      const next=location&&safePage(location,current.href);
      if(!next) return res.status(200).json({image:null});
      current=next;
    }
    if(!response?.ok||!/text\/html|application\/xhtml\+xml/i.test(response.headers.get("content-type")||""))
      return res.status(200).json({image:null});

    const html=(await response.text()).slice(0,1500000),candidates=[];
    for(const m of html.matchAll(/<(?:meta|link)\b[^>]*>/gi)) {
      const a=attrs(m[0]),key=(a.property||a.name||a.rel||"").toLowerCase();
      if(["og:image","og:image:url","twitter:image","twitter:image:src","image_src"].includes(key))
        candidates.push(a.content||a.href);
    }
    for(const m of html.matchAll(/<img\b[^>]*>/gi)) {
      const a=attrs(m[0]);
      candidates.push(a["data-src"],a["data-lazy-src"],a["data-original"],a.src);
      candidates.push(...srcsetCandidates(a.srcset||a["data-srcset"]));
    }
    const found=candidates.map(v=>safeImage(v,current.href))
      .find(v=>v&&!/\.(?:svg)(?:$|\?)/i.test(v.pathname));
    return res.status(200).json({image:found?.href||null});
  } catch {
    return res.status(200).json({image:null});
  }
};
