"use strict";
const base = () => "/api/users/" + currentUser.userId;
const today = () => {
    const d = new Date();
    return [d.getFullYear(), String(d.getMonth()+1).padStart(2,"0"), String(d.getDate()).padStart(2,"0")].join("-");
};
const el = (tag, text, cls) => {
    const n = document.createElement(tag);
    if (text != null) n.textContent = text;
    if (cls) n.className = cls;
    return n;
};
function field(label, control) { const n=el("label",label); n.append(control); return n; }
function input(type, value="", min=null, max=null, required=true) {
    const n=el("input"); n.type=type; n.value=value ?? ""; n.required=required;
    if(min!=null)n.min=min;if(max!=null)n.max=max;
    if(type==="number")n.step="any"; return n;
}
function select(options,value) {
    const n=el("select"); for(const [key,label] of Object.entries(options)){ const o=el("option",label);o.value=key;n.append(o); }
    if(value!=null)n.value=value; return n;
}
function btn(label, action) {const b=el("button",label,"secondary");b.type="button";b.onclick=action;return b;}
function message(text,error=false) { $("actionMessage").textContent=text; $("actionMessage").classList.toggle("error",error); }
async function write(path, data, method="POST") {
    const csrf=await requestJSON("/api/auth/csrf");
    return requestJSON(path,{method,headers:{"Content-Type":"application/json",[csrf.headerName]:csrf.token},body:JSON.stringify(data)});
}
function bind(id, handler) {
    $(id).onsubmit=async e=>{
        e.preventDefault(); const form=e.currentTarget;
        if(!form.reportValidity())return;
        const b=form.querySelector('button:not([type="button"])');
        if(b)b.disabled=true;message("处理中…");
        try {await handler();message("操作成功");}
        catch(err){message(err.message,true);}
        finally{if(id==="aiForm"){aiBusy=false;renderAiStatus();}else if(b)b.disabled=false;}
    };
}
function showPage(page) {
    document.querySelectorAll("[data-view]").forEach(n=>n.classList.toggle("hidden",n.dataset.view!==page));
    document.querySelectorAll("[data-page]").forEach(n=>n.classList.toggle("secondary",n.dataset.page!==page));
    message("");
}
document.querySelectorAll("[data-page]").forEach(n=>n.onclick=()=>showPage(n.dataset.page));
$("logout").onclick=async()=>{
    const csrf=await requestJSON("/api/auth/csrf");
    const f=el("form"); f.method="POST"; f.action="/logout";
    const token=input("hidden",csrf.token);token.name="_csrf";f.append(token);document.body.append(f);f.submit();
};
const bodyFields={weightKg:["体重 kg",10,300],bodyFatPercentage:["体脂 %",3,60],waistCircumferenceCm:["腰围 cm",30,200],chestCircumferenceCm:["胸围 cm",40,200],leftArmCircumferenceCm:["左臂围 cm",10,80],rightArmCircumferenceCm:["右臂围 cm",10,80],thighCircumferenceCm:["大腿围 cm",20,120]};
for(const [key,[label,min,max]] of Object.entries(bodyFields)){
    const n=input("number","",min,max,false);n.name=key;$("bodyEditFields").append(field(label,n));
}
bind("bodyEdit",async()=>{
    const data={};for(const i of $("bodyEditFields").querySelectorAll("input"))if(i.value!=="")data[i.name]=Number(i.value);
    if(!Object.keys(data).length)throw Error("请至少填写一项");
    const profile=await write(profileBase(),data,"PATCH");renderBody(profile);await loadHistory();$("bodyEdit").reset();
});
for(const [key,label] of Object.entries(exerciseNames)){const o=el("option",label);o.value=key;$("strengthExercise").append(o);}
function strengthRow(){
    const row=el("div",null,"set-row"), pull=$("strengthExercise").value==="pullUp";
    const mode=select({BODYWEIGHT:"自重",WEIGHTED:"负重",ASSISTED:"辅助"}),w=input("number",0,0,500),r=input("number",8,1),rir=input("number","",0,5,false);r.step=1;rir.step=1;
    if(pull){row.append(field("模式",mode));mode.onchange=()=>{w.disabled=mode.value==="BODYWEIGHT";if(w.disabled)w.value=0;};mode.onchange();}
    row.append(field("重量 kg",w),field("次数",r),field("RIR",rir),btn("移除",()=>row.remove()));
    row.read=()=>({...(pull?{mode:mode.value}:{}),weightKg:Number(w.value),reps:Number(r.value),rir:rir.value===""?null:Number(rir.value)});
    $("strengthRows").append(row);
}
$("strengthExercise").onchange=()=>{$("strengthRows").replaceChildren();strengthRow();};
$("addStrength").onclick=strengthRow;strengthRow();
bind("strengthEdit",async()=>{
    const data=Array.from($("strengthRows").children,n=>n.read());if(!data.length)throw Error("至少记录一组");
    const profile=await write(profileBase()+"/strength",{[$("strengthExercise").value]:data},"PATCH");renderStrength(profile);
});
const goalOptions={MUSCLE_GAIN:"增肌",FAT_LOSS:"减脂",STRENGTH:"力量",ENDURANCE:"耐力",SPORT_PERFORMANCE:"专项表现"};
const goalKeys=Object.keys(goalOptions);
function ranks(values=goalKeys) {
    $("goalRanks").replaceChildren();
    values.forEach((v,i)=>{const s=select(goalOptions,v);$("goalRanks").append(field("优先级 "+(i+1),s));});
}
ranks();let existingGoal=false;
async function loadGoals(){
    try {const g=await requestJSON(base()+"/goals/current");existingGoal=true;ranks(g.goalPriorities);$("goalDetails").value=g.specificGoalDetails||"";}
    catch(e){if(e.status!==404)throw e;existingGoal=false;}
    const history=await requestJSON(base()+"/goals/history");
    $("goalHistory").replaceChildren(el("h3","目标历史"));
    for(const g of history)$("goalHistory").append(el("p","版本 "+g.version+" · "+g.goalPriorities.map(k=>goalOptions[k]).join(" / ")));
}
bind("goalForm",async()=>{
    const values=Array.from($("goalRanks").querySelectorAll("select"),s=>s.value);
    if(new Set(values).size!==5)throw Error("五个优先级必须各不相同");
    await write(base()+"/goals"+(existingGoal?"/versions":""),{goalPriorities:values,specificGoalDetails:$("goalDetails").value});await loadGoals();
});
const muscleGroups={"":"未分类",CHEST:"胸",BACK:"背",SHOULDERS:"肩",QUADRICEPS:"股四头",HAMSTRINGS:"大腿后侧",GLUTES:"臀",CALVES:"小腿",BICEPS:"二头",TRICEPS:"三头",CORE:"核心",OTHER:"其他"};
function volumeSummary(exercises,planned){
    const counts={};
    for(const e of exercises){const g=e.muscleGroup||"";const sets=planned?(e.plannedSets||e.sets):e.completedSets;counts[g]=(counts[g]||0)+sets.filter(s=>s.setType==="WORKING").length;}
    return Object.entries(counts).map(([g,n])=>muscleGroups[g]+" "+n+" 组").join(" · ")||"暂无工作组";
}
function exerciseEditor(host, planned, data={}) {
    const box=el("div",null,"entry"), name=input("text",data.exerciseName||"");
    const group=select(muscleGroups,data.muscleGroup||"");box.append(field("动作名称",name),field("主要训练部位（可选）",group));
    const sets=el("div");box.append(sets);
    function addSet(value={}) {
        const row=el("div",null,"set-row");
        const type=select({WORKING:"工作组",WARM_UP:"热身"},value.setType||"WORKING");
        const weight=input("number",value.weightKg??0,-500,500);
        const reps=input("number",planned?(value.minReps??8):(value.reps??8),1);reps.step=1;
        const end=input("number",planned?(value.maxReps??10):(value.rir??""),planned?1:0,planned?null:5,planned);end.step=1;
        row.append(field("类型",type),field("kg",weight),field(planned?"最少次数":"次数",reps),field(planned?"最多次数":"RIR",end),btn("移除",()=>row.remove()));
        row.read=()=>({setType:type.value,weightKg:Number(weight.value),...(planned?{minReps:Number(reps.value),maxReps:Number(end.value)}:{reps:Number(reps.value),rir:end.value===""?null:Number(end.value)})});
        sets.append(row);
    }
    const initial=planned?(data.sets||data.plannedSets):(data.completedSets);
    (initial?.length?initial:[{}]).forEach(addSet);
    box.append(btn("+ 组",()=>addSet(sets.lastElementChild?.read()||{})),btn("移除动作",()=>box.remove()));
    box.read=()=>{const rows=Array.from(sets.children,n=>n.read());if(!rows.length)throw Error("动作至少需要一组");return {exerciseName:name.value,muscleGroup:group.value||null,[planned?"sets":"completedSets"]:rows};};
    host.append(box);
}
$("workoutDate").value=today();$("planDate").value=today();$("aiDate").value=today();
$("addWorkout").onclick=()=>exerciseEditor($("workoutExercises"),false);
bind("workoutForm",async()=>{
    await write(base()+"/workouts",{date:$("workoutDate").value,completedExercises:Array.from($("workoutExercises").children,n=>n.read()),feedbackText:$("feedback").value});
    $("workoutExercises").replaceChildren();$("feedback").value="";await loadEntries("workouts",true);
});
function renderPlan(data={}) {
    if(data.startDate)$("planDate").value=data.startDate;
    if(data.weekNumber)$("weekNumber").value=data.weekNumber;
    $("planDays").replaceChildren();
    for(let i=0;i<7;i++){
        const day=data.days?.[i]||{},box=el("details",null,"entry"), summary=el("summary","第 "+(i+1)+" 天");
        const type=select({REST:"休息",TRAINING:"训练",ACTIVE_RECOVERY:"主动恢复"},day.dayType||"REST");
        const name=input("text",day.workoutName||"",null,null,false),ex=el("div");
        const add=btn("+ 动作",()=>exerciseEditor(ex,true));
        box.append(summary,field("日类型",type),field("训练主题（可选）",name),ex,add);
        (day.exercises||[]).forEach(d=>exerciseEditor(ex,true,d));
        function sync(){summary.textContent="第 "+(i+1)+" 天 · "+(name.value||type.selectedOptions[0].textContent);}
        type.onchange=sync;name.oninput=sync;sync();
        box.read=()=>({workoutName:name.value,dayType:type.value,exercises:Array.from(ex.children,n=>n.read())});
        $("planDays").append(box);
    }
}
renderPlan();
bind("planForm",async()=>{
    const data={startDate:$("planDate").value,weekNumber:Number($("weekNumber").value),days:Array.from($("planDays").children,n=>n.read())};
    await write(base()+"/plans",data);await loadEntries("plans",true);
});
const pages={plans:0,workouts:0};
function exerciseLine(e,plan){
    const sets=plan?(e.plannedSets||e.sets):e.completedSets;
    return e.exerciseName+" · "+sets.map(s=>s.weightKg+" kg × "+(plan?s.minReps+"–"+s.maxReps:s.reps)+(s.rir!=null?" RIR "+s.rir:"")+(s.setType==="WARM_UP"?" 热身":"")).join("；");
}
async function loadEntries(kind,reset=false){
    const plan=kind==="plans",container=$(plan?"planHistory":"workoutHistory"),more=$(plan?"morePlans":"moreWorkouts");
    if(reset){pages[kind]=0;container.replaceChildren();}
    const rows=await requestJSON(base()+"/"+kind+"?page="+pages[kind]);pages[kind]++;
    if(!rows.length&&reset)container.append(el("p","暂无记录","muted"));
    more.disabled=rows.length<30;
    for(const entry of rows){
        const d=entry.data,box=el("details",null,"entry");
        box.append(el("summary",entry.date+(plan?" · 周期 "+d.weekNumber:" · "+d.completedExercises.length+" 个动作")));
        if(plan){
            box.append(el("p","周期工作组 · "+volumeSummary(d.days.flatMap(day=>day.exercises),true)));
            d.days.forEach((day,i)=>{box.append(el("p","第 "+(i+1)+" 天 · "+(day.workoutName||day.dayType)));day.exercises.forEach(e=>box.append(el("p",exerciseLine(e,true),"small")));});
            box.append(btn("载入编辑",()=>{renderPlan(d);showPage("plan");}));
            box.append(btn("从此周期选一天记录",()=>{const day=select(Object.fromEntries(d.days.map((x,i)=>[i,"第 "+(i+1)+" 天 "+(x.workoutName||x.dayType)])));box.append(day,btn("载入训练",()=>{if($("workoutExercises").children.length){message("请先保存当前训练",true);return;}for(const e of d.days[Number(day.value)].exercises)exerciseEditor($("workoutExercises"),false,{exerciseName:e.exerciseName,muscleGroup:e.muscleGroup,completedSets:(e.plannedSets||e.sets).map(s=>({setType:s.setType,weightKg:s.weightKg,reps:s.minReps}))});showPage("workout");}));}));
        }else{box.append(el("p","工作组 · "+volumeSummary(d.completedExercises,false)));d.completedExercises.forEach(e=>box.append(el("p",exerciseLine(e,false))));if(d.feedback?.feedbackText)box.append(el("p",d.feedback.feedbackText,"output"));}
        container.append(box);
    }
}
$("morePlans").onclick=()=>loadEntries("plans").catch(e=>message(e.message,true));
$("moreWorkouts").onclick=()=>loadEntries("workouts").catch(e=>message(e.message,true));
let aiConfig={configured:false,chatgpt:{available:false,connected:false,sharing:false}};
let aiBusy=false;
function renderAiStatus(){
    const c=aiConfig.chatgpt||{};
    const useChatgpt=$("aiProvider").value==="CHATGPT";
    $("aiStatus").textContent=useChatgpt?"当前使用 ChatGPT 订阅额度（需授权）":"当前使用独立 API Key";
    $("chatgptStatus").textContent=!c.available?"本地账号连接尚未安装或启用":c.sharing?"ChatGPT 已连接并授权使用额度":c.connected?"账号已连接，尚未授权额度":"尚未连接 ChatGPT";
    $("connectChatgpt").disabled=aiBusy||!c.available||c.sharing;
    $("disconnectChatgpt").disabled=aiBusy||!c.available||!c.connected;
    $("aiProvider").disabled=aiBusy;
    $("aiSubmit").disabled=aiBusy||!(useChatgpt?c.sharing:aiConfig.configured);
}
async function refreshAiStatus(){
    aiConfig=await requestJSON(base()+"/ai/status");
    renderAiStatus();
}
$("aiProvider").onchange=renderAiStatus;
async function changeChatgpt(action){
    aiBusy=true;renderAiStatus();
    $("chatgptStatus").textContent=action==="connect"?"请在打开的浏览器窗口完成登录与授权…":"正在断开…";
    try{
        aiConfig.chatgpt=await write(base()+"/ai/chatgpt/"+action,{});
        if(action==="connect"&&aiConfig.chatgpt.sharing)$("aiProvider").value="CHATGPT";
    }catch(e){message(e.message,true);}
    finally{
        aiBusy=false;
        try{await refreshAiStatus();}catch(e){message(e.message,true);renderAiStatus();}
    }
}
$("connectChatgpt").onclick=()=>changeChatgpt("connect");
$("disconnectChatgpt").onclick=()=>changeChatgpt("disconnect");
function aiExerciseLine(ex){
    const sets=ex.plannedSets||ex.sets||[], groups=[];
    for(const set of sets){
        const weight=set.weightKg===0?"自重":set.weightKg<0?"辅助 "+Math.abs(set.weightKg)+" kg":set.weightKg+" kg";
        const reps=set.minReps===set.maxReps?String(set.minReps):set.minReps+"–"+set.maxReps;
        const desc=(set.setType==="WARM_UP"?"热身 · ":"")+weight+" × "+reps+" 次";
        if(groups.at(-1)?.desc===desc)groups.at(-1).count++;
        else groups.push({desc,count:1});
    }
    return ex.exerciseName+" · "+groups.map(g=>g.desc+" × "+g.count+" 组").join("；");
}
function renderAiReport(result,mode){
    const host=$("aiAdvice");host.replaceChildren();
    const report=result.report;
    if(!report){
        const fallback=el("div",null,"ai-panel");
        fallback.append(el("h3","本次 AI 建议"),el("p",result.advice||"暂无建议","output"));
        host.append(fallback);return;
    }
    const summary=el("div",null,"ai-summary");
    summary.append(el("div","核心结论","ai-caption"),el("h3",report.summary||"本次 AI 建议"));
    host.append(summary);
    if(report.warning)host.append(el("div",report.warning,"ai-warning"));
    const volume=Array.isArray(report.volume)?report.volume:[];
    if(volume.length){
        const panel=el("div",null,"ai-panel");
        const comparison=report.comparisonDate;
        panel.append(el("h3",comparison?"各肌群工作组对比":"本周期工作组"),
            el("p",comparison?`对比 ${comparison} 保存的计划与本次草案；不代表实际完成量。`:"根据本次草案统计；没有可比较的原计划。","ai-caption"),
            el("p","仅统计标记为工作组的组数，按动作主要训练部位归类。","ai-caption"));
        const max=Math.max(1,...volume.flatMap(v=>[v.previousSets??0,v.proposedSets]));
        for(const v of volume){
            const row=el("div",null,"ai-volume-row");
            row.append(el("strong",muscleGroups[v.muscleGroup]||"未分类"));
            const bars=el("div",null,"ai-volume-bars");
            function bar(label,value,before){
                const line=el("div",null,"ai-volume-bar"),track=el("div",null,"ai-track"),fill=el("div",null,"ai-fill"+(before?" before":""));
                fill.style.width=Math.max(0,Math.min(100,value/max*100))+"%";
                track.append(fill);line.append(el("span",label),track,el("span",String(value)));bars.append(line);
            }
            if(v.previousSets!=null)bar("原计划",v.previousSets,true);
            bar("建议",v.proposedSets,false);
            row.append(bars);
            const change=v.previousSets==null?null:v.proposedSets-v.previousSets;
            row.append(el("span",change==null?v.proposedSets+"组":(change>0?"+":"")+change+"组","ai-delta"));
            panel.append(row);
        }
        host.append(panel);
    }
    for(const section of report.sections||[]){
        const box=el("details");
        // Actionable changes and recovery warnings are visible by default; reasoning is expandable.
        box.open=["actions","changes","schedule","recovery"].includes(section.key);
        box.append(el("summary",section.title));
        const list=el("ul");
        for(const item of section.items||[])list.append(el("li",item,"output"));
        box.append(list);host.append(box);
    }
    if(result.draft&&Array.isArray(result.draft.days)){
        const panel=el("details");panel.open=mode==="GENERATE";
        panel.append(el("summary","七日计划草案 · 展开动作明细"),
            el("p",result.draft.startDate+" 起 · 未保存，可在确认后编辑","ai-caption"));
        result.draft.days.forEach((day,i)=>{
            const entry=el("div",null,"ai-day");
            const dayType={TRAINING:"训练",REST:"休息",ACTIVE_RECOVERY:"主动恢复"}[day.dayType]||day.dayType;
            entry.append(el("strong",`第 ${i+1} 天 · ${day.workoutName||dayType}`));
            if(day.exercises?.length){const list=el("ul");for(const ex of day.exercises)list.append(el("li",aiExerciseLine(ex)));entry.append(list);}
            panel.append(entry);
        });
        host.append(panel);
    }
}
let draft=null;
bind("aiForm",async()=>{
    aiBusy=true;renderAiStatus();
    draft=null;$("applyDraft").classList.add("hidden");$("aiAdvice").classList.remove("hidden");$("aiAdvice").textContent="AI 正在处理，请稍候…";
    try {
        const mode=$("aiMode").value;
        const result=await write(base()+"/ai/advice",{mode,notes:$("aiNotes").value,startDate:$("aiDate").value,provider:$("aiProvider").value});
        renderAiReport(result,mode);draft=result.draft;
        if(draft)$("applyDraft").classList.remove("hidden");
    }catch(e){$("aiAdvice").textContent="AI 请求失败："+e.message;throw e;}
});
$("applyDraft").onclick=()=>{if(draft){renderPlan(draft);showPage("plan");}};
let modulesInitialized=false;
async function initModules(){
    if(modulesInitialized)return;modulesInitialized=true;
    const tasks=[loadGoals(),loadEntries("plans",true),loadEntries("workouts",true),refreshAiStatus().then(()=>{if(!aiConfig.chatgpt?.sharing&&aiConfig.configured)$("aiProvider").value="API_KEY";renderAiStatus();})];
    const results=await Promise.allSettled(tasks);
    if(results.some(r=>r.status==="rejected"))message("部分模块加载失败，请刷新页面重试",true);
}
