"use strict";
const $ = id => document.getElementById(id);
let mode = "BUILD", deadline = 0, lines = ["LUMA · type help"];
const links = {github:"https://github.com/",calendar:"https://calendar.google.com/",search:"https://www.google.com/"};
function update() {
  const now = new Date();
  $("clock").textContent = now.toLocaleTimeString([], {hour:"2-digit", minute:"2-digit",hour12:false});
  $("date").textContent = now.toLocaleDateString([], {weekday:"long", day:"numeric",month:"long"});
  const left = Math.max(0,Math.ceil((deadline-Date.now())/1000));
  $("focus").textContent = left ? String(Math.floor(left/60)).padStart(2,"0")+":"+String(left%60).padStart(2,"0") : "Ready";
}
function render(line) {
  if(line) lines.push(line);
  lines = lines.slice(-20);
  $("output").textContent = lines.join("\n");
  $("output").scrollTop = $("output").scrollHeight;
}
function execute(raw) {
  let cmd = raw.trim().toLowerCase();
  if (cmd === "luma" || cmd === "hey luma") cmd="help";
  else cmd=cmd.replace(/^(?:hey )?luma[,:]?\s+/, "");
  if (!cmd) return;
  if (cmd==="help") render("help · status · focus 25 · focus stop · mode study/build/founder · open github/calendar/search · appearance · clear");
  else if(cmd==="clear"){lines=[];render();}
  else if(cmd==="status") render(mode+" · "+$("focus").textContent+" · web companion");
  else if(cmd==="focus stop"){deadline=0;update();render("Focus stopped.");}
  else if(/^focus [0-9]{1,3}$/.test(cmd)&&+cmd.slice(6)>=1&&+cmd.slice(6)<=180){deadline=Date.now()+60000*Number(cmd.slice(6));update();render("Focus started.");}
  else if(/^mode (study|build|founder)$/.test(cmd)){mode=cmd.slice(5).toUpperCase();$("mode").textContent=mode;render("Mode "+mode);}
  else if(cmd.startsWith("open ")&&Object.hasOwn(links,cmd.slice(5))){window.open(links[cmd.slice(5)],"_blank","noopener,noreferrer");render("Web shortcut requested.");}
  else if(cmd==="appearance"){ $("appearance").open=true; $("appearance").scrollIntoView({block:"start"}); }
  else if(cmd==="recall")render("Encrypted notes are available in the Android and desktop editions, not the web companion.");
  else render("Unknown command. Type help.");
}
$("terminal").addEventListener("submit",e=>{e.preventDefault();execute($("command").value);$("command").value="";});
document.querySelectorAll("[data-command]").forEach(b=>b.addEventListener("click",()=>execute(b.dataset.command)));
update();setInterval(update,1000);
if("serviceWorker" in navigator&&window.isSecureContext) navigator.serviceWorker.register("./sw.js").catch(()=>{});

const walls={"Graphite":"radial-gradient(ellipse at 90% 30%,#20302a 0%,transparent 47%)","Obsidian":"linear-gradient(140deg,#070909,#252c29)","Slate":"linear-gradient(140deg,#101b29,#263b50)","Warm sand":"linear-gradient(140deg,#261b15,#584535)"};
const colors={"Pearl":"#f1f3ef","Sage":"#c1d4bd","Ice blue":"#a2d4ef","Sand":"#e0c6a2","Lavender":"#c9bcf1","Rose":"#efaebc"};
let customURL=null, photoGeneration=0;
function readPref(key,fallback,choices){try{const s=localStorage.getItem("yugen-"+key);return Object.hasOwn(choices,s)?s:fallback;}catch(_){return fallback;}}
function storePref(key,value){try{localStorage.setItem("yugen-"+key,value);}catch(_){}}
$("wallpaper").value=readPref("wall","Graphite",walls);
$("icon-color").value=readPref("icon","Pearl",colors);
function applyLook(){
  document.documentElement.style.setProperty("--wallpaper",customURL?'linear-gradient(#0d111099,#0d1110bb), url("'+customURL+'")':walls[$("wallpaper").value]||walls.Graphite);
  document.documentElement.style.setProperty("--icon-color",colors[$("icon-color").value]||colors.Pearl);
}
function clearPhoto(){photoGeneration++;if(customURL)URL.revokeObjectURL(customURL);customURL=null;$("photo").value="";}
$("wallpaper").addEventListener("change",()=>{clearPhoto();storePref("wall",$("wallpaper").value);applyLook();$("look-status").textContent="Wallpaper preset selected.";});
$("icon-color").addEventListener("change",()=>{storePref("icon",$("icon-color").value);applyLook();});
$("photo").addEventListener("change",()=>{
  const file=$("photo").files[0];if(!file)return;
  if(!file.type.startsWith("image/")||file.size>15*1024*1024){$("look-status").textContent="Choose an image under 15 MB.";$("photo").value="";return;}
  const generation=++photoGeneration,url=URL.createObjectURL(file),check=new Image();
  check.onload=()=>{
    if(generation!==photoGeneration){URL.revokeObjectURL(url);return;}
    if(check.naturalWidth*check.naturalHeight>25000000){URL.revokeObjectURL(url);$("look-status").textContent="Image exceeds 25 megapixels.";$("photo").value="";return;}
    if(customURL)URL.revokeObjectURL(customURL);customURL=url;applyLook();$("look-status").textContent="Photo applied for this session. Not uploaded.";
  };
  check.onerror=()=>{URL.revokeObjectURL(url);if(generation===photoGeneration)$("look-status").textContent="Cannot read this image.";};
  check.src=url;
});
$("reset-look").addEventListener("click",()=>{clearPhoto();$("wallpaper").value="Graphite";$("icon-color").value="Pearl";storePref("wall","Graphite");storePref("icon","Pearl");applyLook();$("look-status").textContent="Appearance reset.";});
applyLook();
