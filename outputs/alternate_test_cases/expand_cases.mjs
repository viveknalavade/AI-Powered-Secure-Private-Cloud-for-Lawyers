import fs from 'node:fs/promises';
import {FileBlob,SpreadsheetFile} from '@oai/artifact-tool';
const dir='C:/Users/Vivek/OneDrive/Desktop/lawyer/outputs/alternate_test_cases';
const path=`${dir}/ERPNext_Alternative_Test_Cases.xlsx`;
const w=await SpreadsheetFile.importXlsx(await FileBlob.load(path));
// module, title, severity, precondition, data, action, inspection, expected
const additions={
 Functional:[
 ['Customer list','Clear filters restores records','Low','The test user can read three dedicated customers; no default filter excludes them.','Customers: QA Cedar, QA Maple, QA Birch','Open the Customer list, filter to QA Maple and confirm only that fixture is shown.','Clear the filter, reload the list and locate all three fixtures.','All three permitted fixture customers are visible again after the filter is cleared.'],
 ['Sales Order','Decimal rate precision','Medium','A draft service-item order exists; currency precision is 2; no taxes, discounts, pricing rules or rounding adjustment apply.','Quantity: 3; rate: 19.95','Enter quantity 3 and rate 19.95 on the order line and save.','Reload and compare quantity, rate, line amount and net total.','Quantity is 3, rate is 19.95 and both line amount and net total are 59.85.'],
 ['Sales Invoice','Missing customer validation','High','Sales Invoice creation is permitted; a service item and company defaults are available.','Customer: blank; item: QA Service; quantity: 1; rate: 100','Create a Sales Invoice with valid item details but leave Customer empty.','Attempt to save, then check whether a valid saved invoice was created.','The missing customer is identified and the incomplete invoice cannot be saved as a valid invoice.'],
 ['Sales Order','Description change preserves totals','Medium','A draft order has one service item; there are no taxes or discounts.','Quantity: 2; rate: 75; new description: QA revised packaging','Change only the item description to the supplied text and save.','Reload and compare the description, quantity, rate and net total.','The revised description is retained; quantity stays 2, rate stays 75 and net total stays 150.']
 ],
 Integration:[
 ['Customer payment','Allocate one receipt partially across invoices','High','Two unpaid invoices for the same customer and currency exist; no deductions or other allocations apply.','Invoice A: 600; invoice B: 900; receipt: 1000; allocate A: 600 and B: 400','Create and submit a Receive Payment Entry for 1000 with the stated allocations.','Reload both invoices and inspect the Payment Entry allocation totals.','Invoice A outstanding is zero, invoice B outstanding is 500, total allocated is 1000 and unallocated amount is zero.'],
 ['Stock receipt','Cancel material receipt restores stock','High','A dedicated Material Receipt added 7 units to an initial balance of 12; no later dependent movements exist; cancellation is permitted.','Initial quantity: 12; received: 7; current quantity: 19','Cancel the submitted Material Receipt using an authorized account.','Inspect document status and warehouse stock balance for the item.','The receipt is Cancelled and warehouse quantity returns from 19 to 12 with the receipt stock effect reversed.'],
 ['Supplier payment','One payment settles two supplier invoices','High','Two unpaid purchase invoices for the same supplier and currency exist; no deductions or other allocations apply.','Invoice A: 350; invoice B: 650; payment: 1000','Create and submit a Pay Payment Entry allocating 350 to A and 650 to B.','Reload both purchase invoices and inspect payment references.','Both invoices have zero outstanding and the payment allocates exactly 1000 across the two references.'],
 ['Customer payment','Cancel multi-invoice receipt restores both balances','High','Two invoices of 400 and 600 were fully settled by one payment; no other allocations exist and payment cancellation is permitted.','Invoice A: 400; invoice B: 600; payment: 1000','Cancel the Payment Entry that settled both invoices.','Reload both invoices and inspect the cancelled payment references.','Invoice A outstanding returns to 400 and invoice B outstanding returns to 600; the cancelled payment no longer settles either invoice.']
 ],
 System:[
 ['Browser compatibility','Partial payment consistency across browsers','Medium','Chrome, Firefox and Edge are available; each browser has a separate unpaid invoice of 1000 for a test customer; same currency and no deductions apply.','Three independent invoices: 1000 each; payment per invoice: 250','In each browser, create and submit a Payment Entry allocating 250 to its dedicated invoice.','Reload each invoice and compare outstanding balances and saved payment references.','Each invoice shows outstanding 750 and exactly one payment allocation of 250; the flow is usable in all three browsers.'],
 ['Permissions','Read access denied after role removal','High','A dedicated user has Customer Read through one test role only; no document shares or alternative roles grant access; an administrator can remove that role.','Target: dedicated QA customer; user: qa.revoked@example.com','As administrator remove the granting role, then sign out and sign back in as the affected user.','Attempt to open the previously accessible customer through both its list and direct URL.','The customer record cannot be read through either route after the new login.']
 ]};
let total=0;
for(const [name,oldCount,type,prefix] of [['Functional',20,'FTC','FUNC'],['Integration',20,'ITC','INT'],['System',10,'STC','SYS']]) {
 const s=w.worksheets.getItem(name);
 const oldEnd=oldCount+5;
 const prior=JSON.stringify(s.getRange(`A1:X${oldEnd}`).values);
 const rows=additions[name].map(([module,title,severity,pre,data,action,inspection,expected],i)=>{
  const id=String(oldCount+i+1).padStart(3,'0');
  return ['BIGSHOT ERPNEXT',`BIGSHOT_ALT_${type}_${id}`,module,severity,`QA instance accessible; authorized test account available. ${pre}`,data,'B01','R1.0',`${prefix}-${id}`,title,'1–4',`1. Open the QA instance and prepare the stated account and test fixtures.\n2. ${action}\n3. ${inspection}\n4. Compare the saved state with the expected result and record actual results.`,data,expected,`Sample: ${expected}`,'Pass','Pass','Pass','Simulated results for illustration only; not executed in any browser.','Vivek','Yash','Sujit',new Date(Date.UTC(2026,8,1+Math.floor(Math.random()*10))),name];
 });
 s.tables.items[0].rows.add(null,rows);
 for(let i=0;i<rows.length;i++) {
  const dest=oldEnd+i+1;
  // Extend existing alternating row styles and validations without changing prior cases.
  s.getRange(`A${dest}:X${dest}`).copyFrom(s.getRange(`A${dest%2===0?6:7}:X${dest%2===0?6:7}`),'all');
  s.getRange(`A${dest}:X${dest}`).values=[rows[i]];
  s.getRange(`A${dest}:X${dest}`).format.rowHeight=170;
 }
 if(JSON.stringify(s.getRange(`A1:X${oldEnd}`).values)!==prior) throw Error(`Original content changed: ${name}`);
 const last=oldEnd+rows.length;
 s.getRange(`W${oldEnd+1}:W${last}`).setNumberFormat('yyyy-mm-dd');
 for(const col of ['P','Q','R']) s.getRange(`${col}${oldEnd+1}:${col}${last}`).dataValidation={rule:{type:'list',values:['Not Run','Pass','Fail','Blocked','Not Applicable']}};
 const ids=s.getRange(`B6:B${last}`).values.flat();
 if(new Set(ids).size!==ids.length) throw Error('Duplicate IDs');
 total+=ids.length;
 console.log((await w.inspect({kind:'table',range:`${name}!B${oldEnd+1}:D${last}`,tableMaxRows:4,tableMaxCols:3,maxChars:1200})).ndjson);
 const preview=await w.render({sheetName:name,range:`J${oldEnd+1}:N${oldEnd+2}`,scale:1,format:'png'});
 await fs.writeFile(`${dir}/${name}_added_preview.png`,new Uint8Array(await preview.arrayBuffer()));
}
if(total!==60) throw Error(`Unexpected count ${total}`);
console.log((await w.inspect({kind:'match',searchTerm:'#REF!|#DIV/0!|#VALUE!|#NAME\\?',options:{useRegex:true,maxResults:20},maxChars:500})).ndjson);
await (await SpreadsheetFile.exportXlsx(w)).save(path);
console.log('Saved 60 cases: 24 Functional, 24 Integration, 12 System. Original 50 preserved.');
