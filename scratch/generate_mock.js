const fs = require('fs');

const titles = [
  "AI-driven Traffic Optimization", "Smart Campus Navigation", "Medical Image Classification Dashboard",
  "Robotics Sorting Simulation System", "Green Travel Carbon Tracker", "Blind Recruitment Evaluation Portal",
  "Blockchain-based Credential Verification", "IoT Smart Home Energy Manager", "Machine Learning in Financial Forecasting",
  "AR-enhanced Educational Companion", "Wearable Health Monitoring Platform", "Cloud-native Microservices Architecture",
  "Automated Source Code Vulnerability Scanner", "Virtual Reality Surgical Simulator", "Predictive Maintenance in Manufacturing",
  "Edge Computing Privacy Preserver", "NLP-based Automated Helpdesk", "Smart Grid Load Balancing",
  "Autonomous Drone Surveillance System", "Data Vis for Climate Change Analytics"
];

const tagsPool = [["AI", "Vue", "Spring"], ["Map", "UX"], ["Deep Learning", "Dashboard"], ["Robotics", "CV", "Simulation"], ["Sustainability", "Data"], ["HR Tech", "Portal"], ["Blockchain", "Security"], ["IoT", "Hardware"], ["FinTech", "ML"], ["AR", "Unity"], ["Healthcare", "IoT"], ["Cloud", "DevOps"], ["Security", "Code Analysis"], ["VR", "Medical"], ["Industry 4.0", "AI"], ["Edge Computing", "Privacy"], ["NLP", "Chatbot"], ["Smart Grid", "Energy"], ["Drones", "CV"], ["Big Data", "Vis"]];

const departments = [
  "产金融合学院", "设计学院", "西浦慧湖药学院", "智能机器人学院", 
  "芯片学院", "智能工程学院", "西浦国际商学院", "物联网学院",
  "影视与创意科技学院", "理学院", "数学物理学院", "人文社科学院",
  "人工智能与先进计算学院", "智造生态学院"
];

const names = ["Alice", "Brian", "Cathy", "Daniel", "Eva", "Frank", "Grace", "Helen", "Ian", "Jenny", "Kevin", "Luna", "Mike", "Nina", "Oscar", "Sam", "Tom", "Jerry", "Lily", "Rose", "John", "Doe"];

function randomTeam() {
  const size = Math.floor(Math.random() * 3) + 2;
  const team = [];
  for(let i=0; i<size; i++) {
    const f1 = names[Math.floor(Math.random()*names.length)];
    const f2 = names[Math.floor(Math.random()*names.length)];
    team.push(`${f1} ${f2}`);
  }
  return team;
}

const projects = [];
const years = [...Array(8).fill(2025), ...Array(6).fill(2024), ...Array(6).fill(2023)];

for (let i = 0; i < 20; i++) {
  const p = {
    id: i + 1,
    title: titles[i],
    year: years[i],
    supervisor: `Prof. ${names[i%names.length]}`,
    department: departments[i % departments.length],
    summary: `This is a comprehensive research project on ${titles[i]}, demonstrating innovative approaches and solid engineering practices.`,
    tags: tagsPool[i],
    likes: Math.floor(Math.random() * 400) + 50,
    liked: Math.random() > 0.7,
    team: randomTeam(),
    cover: `/posters/A4-${i + 1}.pdf`
  };
  projects.push(p);
}

// 1. Rewrite src/mock/showcaseData.js
const mockContent = `export const showcaseProjects = ${JSON.stringify(projects, null, 4)};\n`;
fs.writeFileSync('d:/01_Workspace/code/CPT202-Group-Work/frontend/cpt202-frontend/src/mock/showcaseData.js', mockContent, 'utf-8');

// 2. Patch init-data.json
const initDataPath = 'd:/01_Workspace/code/CPT202-Group-Work/backend/src/main/resources/init-data.json';
const initDataStr = fs.readFileSync(initDataPath, 'utf8');
const initData = JSON.parse(initDataStr);

const backendProjects = projects.map(p => ({
  teacherIndex: Math.floor(Math.random() * (initData.teachers ? initData.teachers.length : 1)), // Use random teacher
  title: p.title,
  description: p.summary,
  requiredSkills: p.tags,
  capacity: 5,
  currentMembers: p.team.length,
  raPositions: 0,
  tags: p.tags,
  posterUrl: p.cover,
  status: 'COMPLETED',
  academicYear: p.year,
  likesCount: p.likes,
  isExcellent: p.likes > 200
}));

if (!initData.projects) initData.projects = [];
initData.projects.push(...backendProjects);

fs.writeFileSync(initDataPath, JSON.stringify(initData, null, 2), 'utf-8');
console.log('Successfully generated 20 mock projects and patched init-data.json');
