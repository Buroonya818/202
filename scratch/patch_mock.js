const fs = require('fs');
const path = require('path');

const filePath = path.resolve('backend/src/main/resources/init-data.json');
let data = JSON.parse(fs.readFileSync(filePath, 'utf8'));

let pdfProjects = data.projects.filter(p => p.posterUrl && p.posterUrl.endsWith('.pdf'));

if (pdfProjects.length !== 20) {
    console.error('Expected 20 PDF projects, found', pdfProjects.length);
}

// 8 for 2025, 6 for 2024, 6 for 2023
let yearDistribution = [
    ...Array(8).fill(2025),
    ...Array(6).fill(2024),
    ...Array(6).fill(2023)
];

// Give them random likes and assign years
pdfProjects.forEach((p, index) => {
    p.status = 'COMPLETED';
    p.academicYear = yearDistribution[index] || 2023; // fallback if more than 20
    p.likesCount = Math.floor(Math.random() * 450) + 50; // 50 to 500
    p.isExcellent = false;
});

// For each year, set the highest likes to excellent
const years = [2025, 2024, 2023];
years.forEach(year => {
    let yearProjects = pdfProjects.filter(p => p.academicYear === year);
    if (yearProjects.length > 0) {
        let sorted = yearProjects.sort((a, b) => b.likesCount - a.likesCount);
        sorted[0].isExcellent = true;
    }
});

fs.writeFileSync(filePath, JSON.stringify(data, null, 2), 'utf8');
console.log('Successfully updated init-data.json with academicYear, likesCount, isExcellent');
