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
  if (cmd==="help") render("help · status · focus 25 · focus stop · mode study/build/founder · open github/calendar/search · clear");
  else if(cmd==="clear"){lines=[];render();}
  else if(cmd==="status") render(mode+" · "+$("focus").textContent+" · web companion");
  else if(cmd==="focus stop"){deadline=0;update();render("Focus stopped.");}
  else if(/^focus [0-9]{1,3}$/.test(cmd)&&+cmd.slice(6)>=1&&+cmd.slice(6)<=180){deadline=Date.now()+60000*Number(cmd.slice(6));update();render("Focus started.");}
  else if(/^mode (study|build|founder)$/.test(cmd)){mode=cmd.slice(5).toUpperCase();$("mode").textContent=mode;render("Mode "+mode);}
  else if(cmd.startsWith("open ")&&Object.hasOwn(links,cmd.slice(5))){window.open(links[cmd.slice(5)],"_blank","noopener,noreferrer");render("Web shortcut requested.");}
  else if(cmd==="recall")render("Encrypted notes are available in the Android and desktop editions, not the web companion.");
  else render("Unknown command. Type help.");
}
$("terminal").addEventListener("submit",e=>{e.preventDefault();execute($("command").value);$("command").value="";});
document.querySelectorAll("[data-command]").forEach(b=>b.addEventListener("click",()=>execute(b.dataset.command)));
update();setInterval(update,1000);
if("serviceWorker" in navigator&&window.isSecureContext) navigator.serviceWorker.register("./sw.js").catch(()=>{});
