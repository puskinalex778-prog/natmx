/* Локально: node tests/ui-smoke.cjs. Нужен Playwright и Chromium (без npm-сборки UI). */
const {chromium}=require('playwright');const assert=require('node:assert/strict');const path=require('node:path');const fs=require('node:fs');
(async()=>{
 const browser=await chromium.launch({executablePath:process.env.CHROMIUM_PATH||'/usr/bin/chromium',headless:true,args:['--no-sandbox']});
 const page=await browser.newPage({viewport:{width:390,height:900},locale:'ru-RU'});const errors=[];page.on('pageerror',e=>errors.push(e.message));page.on('dialog',d=>d.accept());
 const app='file://'+path.resolve(__dirname,'../app/src/main/assets/index.html');await page.goto(app);
 const defaults=await page.evaluate(()=>SmenaCore.defaults());const seed={...defaults,startDate:'2026-12-01',cycle:['D','N','R','O'],payEnabled:true,salaryDay:10,advanceDay:25,hourRate:250,nightBonus:20,theme:'light'};
 await page.evaluate(s=>localStorage.setItem('smena_state',JSON.stringify(s)),seed);await page.reload();
 await page.locator('#jumpMonth').fill('2026-12');await page.locator('#jumpMonth').dispatchEvent('change');
 // Кастомный цикл с О, кириллица без разделителей, сохранение.
 await page.click('[data-screen="settings"]');await page.selectOption('#preset','custom');await page.fill('#customCycle','ДНОВ');await page.click('#saveSettings');
 assert.deepEqual(await page.evaluate(()=>JSON.parse(localStorage.getItem('smena_state')).cycle),['D','N','R','O']);
 // Отпуск заранее на период и независимый маркер выплаты.
 await page.click('#planVacation');await page.fill('#rangeFrom','2026-12-10');await page.fill('#rangeTo','2026-12-12');await page.click('#applyRange');
 assert.equal(await page.locator('[data-date="2026-12-10"]').getAttribute('class'),'day-cell V overridden');assert.equal(await page.locator('[data-date="2026-12-10"] .salary-mark').count(),1);
 // Заметка не исполняется как HTML, разовый аванс не меняет статус.
 await page.click('[data-date="2026-12-10"]');await page.check('#dayAdvance');await page.fill('#dayNote','<img src=x onerror=alert(1)> Врач');await page.click('#saveDayExtras');
 assert.equal(await page.locator('[data-date="2026-12-10"] .advance-mark').count(),1);assert.equal(await page.locator('[data-date="2026-12-10"] .note-mark').count(),1);
 // Обмен: смена, а не жёлтая точка; маркер на обеих датах.
 await page.click('[data-date="2026-12-01"]');await page.click('#swapDay');await page.click('[data-date="2026-12-02"]');
 assert.equal(await page.locator('[data-date="2026-12-01"].N .swap-mark').count(),1);assert.equal(await page.locator('[data-date="2026-12-02"].D .swap-mark').count(),1);
 // Отмена возвращает обе даты и удаляет маркеры.
 await page.click('#undoButton');assert.equal(await page.locator('.swap-mark').count(),0);
 // Отсыпной выбирается и отдельно от цикла.
 await page.click('[data-date="2026-12-01"]');await page.click('[data-shift="R"]');assert.equal(await page.locator('[data-date="2026-12-01"].R').count(),1);
 // Фокус удерживается в диалоге, Escape закрывает.
 await page.click('[data-date="2026-12-02"]');await page.press('#closeModal','Tab');assert.equal(await page.evaluate(()=>document.activeElement.dataset.shift),'D');await page.keyboard.press('Escape');assert.equal(await page.locator('#modal.hidden').count(),1);
 // Панель Сменыча, выплаты и годовой обзор; XSS-текст остаётся текстом.
 await page.click('[data-screen="about"]');assert.equal(await page.locator('#yearTable tr').count(),13);assert.match(await page.locator('#monthEvents').innerText(),/onerror=alert/);assert.equal(await page.locator('#monthEvents img').count(),0);
 assert.ok((await page.locator('#upcomingPayments .event-row').count())>0);
 // Экспорты проверяются по содержимому, включая RFC5545-ограничение длины строк.
 const [ics]=await Promise.all([page.waitForEvent('download'),page.click('#exportICS')]);const icsPath=await ics.path(),icsText=fs.readFileSync(icsPath,'utf8');assert.match(icsText,/BEGIN:VCALENDAR/);assert.equal((icsText.match(/BEGIN:VEVENT/g)||[]).length,31);for(const line of icsText.split('\r\n'))assert.ok(Buffer.byteLength(line)<=75);
 const [csv]=await Promise.all([page.waitForEvent('download'),page.click('#exportCSV')]);const csvText=fs.readFileSync(await csv.path(),'utf8');assert.match(csvText,/Заметка/);assert.match(csvText,/Врач/);
 // Тема и компактный режим.
 await page.click('[data-screen="settings"]');await page.selectOption('#theme','dark');await page.check('#compact');await page.click('#saveSettings');assert.equal(await page.locator('html').getAttribute('data-theme'),'dark');assert.match(await page.locator('body').getAttribute('class'),/compact/);
 // Сохранность после перезапуска.
 await page.reload();assert.equal(await page.locator('[data-date="2026-12-10"].V').count(),1);
 assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth),false);
 // Нижнее меню не закрывает основной скроллер.
 assert.ok(await page.evaluate(()=>document.querySelector('main').getBoundingClientRect().bottom<=document.querySelector('.bottom-nav').getBoundingClientRect().top+1));
 assert.deepEqual(errors,[]);await browser.close();console.log('UI smoke: PASS — цикл О/В, отпуск, выплаты, заметки/XSS, обмен, отмена, фокус, сводка, CSV/ICS, тема, сохранность, адаптивность.');
})().catch(e=>{console.error(e);process.exit(1);});
