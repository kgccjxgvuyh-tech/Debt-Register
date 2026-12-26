function formatDinars(n) {
  return `${Number(n || 0).toLocaleString("en-US")} دينار`;
}

function escapeXml(str) {
  return String(str || "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&apos;");
}

function escapeHtml(str) {
  return String(str || "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function toDateObj(ts) {
  if (!ts) return new Date();
  if (typeof ts.toDate === "function") return ts.toDate();
  if (ts instanceof Date) return ts;
  return new Date();
}

function fmtDate(ts) {
  const d = toDateObj(ts);
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}/${m}/${day}`;
}

function fmtTime(ts) {
  const d = toDateObj(ts);
  let h = d.getHours();
  const min = String(d.getMinutes()).padStart(2, "0");
  const suffix = h < 12 ? "صباحاً" : "مساءً";
  h = h % 12 || 12;
  return `${h}:${min} ${suffix}`;
}

export function buildBackupReport(people, transactions, filters) {
  const { personId, opType, fromDate, toDate } = filters;
  const fromMs = fromDate ? new Date(`${fromDate}T00:00:00`).getTime() : null;
  const toMs = toDate ? new Date(`${toDate}T23:59:59.999`).getTime() : null;

  const sorted = [...transactions].sort((a, b) => {
    const tA = toDateObj(a.createdAt).getTime();
    const tB = toDateObj(b.createdAt).getTime();
    if (tA !== tB) return tA - tB;
    return (a.receiptNumber || 0) - (b.receiptNumber || 0);
  });

  const filtered = sorted.filter((tx) => {
    if (personId && tx.personId !== personId) return false;
    const t = tx.type || "DEBT";
    if (opType === "debt" && t !== "DEBT" && t !== "REVERSAL_DEBT") return false;
    if (opType === "payment" && t !== "PAYMENT" && t !== "REVERSAL_PAYMENT") return false;
    const ms = toDateObj(tx.createdAt).getTime();
    if (fromMs !== null && ms < fromMs) return false;
    if (toMs !== null && ms > toMs) return false;
    return true;
  });

  const rows = filtered.map((tx, idx) => {
    const t = tx.type || "DEBT";
    const isDebt = t === "DEBT" || t === "REVERSAL_DEBT";
    const isPayment = t === "PAYMENT" || t === "REVERSAL_PAYMENT";
    let opLabel = "دين";
    if (t === "PAYMENT") opLabel = "تسديد";
    else if (t === "REVERSAL_DEBT") opLabel = "تصحيح دين";
    else if (t === "REVERSAL_PAYMENT") opLabel = "تصحيح تسديد";

    const amt = Number(tx.amount || 0);
    const debtNum = t === "DEBT" ? amt : (t === "REVERSAL_DEBT" ? -amt : 0);
    const payNum = t === "PAYMENT" ? amt : (t === "REVERSAL_PAYMENT" ? -amt : 0);
    const recName = tx.recordedByName || "—";
    const recRole = tx.recordedByRole ? ` (${tx.recordedByRole})` : "";

    return {
      serial: idx + 1,
      personId: tx.personId,
      personName: tx.personName || "",
      opLabel,
      isDebt,
      isPayment,
      debtText: debtNum > 0 ? formatDinars(debtNum) : (debtNum < 0 ? `-${formatDinars(-debtNum)}` : "—"),
      payText: payNum > 0 ? formatDinars(payNum) : (payNum < 0 ? `-${formatDinars(-payNum)}` : "—"),
      remainingText: formatDinars(tx.balanceAfter || 0),
      dateText: fmtDate(tx.createdAt),
      timeText: fmtTime(tx.createdAt),
      recorderText: `${recName}${recRole}`,
      debtNum,
      payNum,
      remainingNum: Number(tx.balanceAfter || 0),
    };
  });

  const totalDebt = rows.reduce((s, r) => s + r.debtNum, 0);
  const totalPaid = rows.reduce((s, r) => s + r.payNum, 0);
  const isUnfiltered = !personId && opType === "all" && !fromDate && !toDate;

  let peopleCount = 0;
  let totalRemaining = 0;
  if (isUnfiltered) {
    peopleCount = people.length;
    totalRemaining = people.reduce((s, p) => s + Number(p.remaining || 0), 0);
  } else if (personId) {
    const p = people.find((x) => x.id === personId);
    peopleCount = p || rows.length ? 1 : 0;
    totalRemaining = p ? Number(p.remaining || 0) : (rows.length ? rows[rows.length - 1].remainingNum : 0);
  } else {
    const ids = new Set(rows.map((r) => r.personId));
    peopleCount = ids.size;
    totalRemaining = people.filter((p) => ids.has(p.id)).reduce((s, p) => s + Number(p.remaining || 0), 0);
  }

  const now = new Date();
  const stamp = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, "0")}-${String(now.getDate()).padStart(2, "0")}`;
  const personLbl = personId ? (people.find((p) => p.id === personId)?.name || "") : "كل الأشخاص";
  const opLbl = opType === "debt" ? "الديون فقط" : (opType === "payment" ? "التسديد فقط" : "كل العمليات");
  const rangeLbl = fromDate && toDate ? `من ${fromDate} إلى ${toDate}` : (fromDate ? `من ${fromDate}` : (toDate ? `حتى ${toDate}` : "الكل"));

  return {
    rows,
    totalDebt,
    totalPaid,
    totalRemaining,
    peopleCount,
    generatedAtText: `${fmtDate(now)} • ${fmtTime(now)}`,
    fileDateStamp: stamp,
    filterSummary: `الشخص: ${personLbl} • النوع: ${opLbl} • الفترة: ${rangeLbl}`,
  };
}

export function buildBackupPrintDocument(report, paperSize) {
  const isThermal = paperSize === "80mm";
  const headers = isThermal
    ? ["ت", "الشخص", "النوع", "الدين", "التسديد", "الباقي"]
    : ["التسلسل", "اسم الشخص", "نوع العملية", "مبلغ الدين", "مبلغ التسديد", "الباقي بعد العملية", "التاريخ", "الوقت", "سجّله"];

  const wrap = document.createElement("div");
  wrap.style.cssText = isThermal
    ? "width:76mm;margin:0 auto;font-family:'Segoe UI',Tahoma,Arial,sans-serif;color:#13241B;direction:rtl;"
    : "width:100%;font-family:'Segoe UI',Tahoma,Arial,sans-serif;color:#13241B;direction:rtl;";

  const hdr = document.createElement("div");
  hdr.style.cssText = "text-align:center;margin-bottom:8px;";
  hdr.innerHTML = `<h1 style="margin:0;color:#0A5C36;font-size:${isThermal ? "15px" : "20px"};">سجل الديون</h1>
    <h2 style="margin:2px 0;color:#0F7444;font-size:${isThermal ? "12px" : "14px"};">جدول الاحتياط</h2>
    <div style="font-size:${isThermal ? "9px" : "10.5px"};color:#5A6E63;">تاريخ الإنشاء: ${escapeHtml(report.generatedAtText)} • ${escapeHtml(report.filterSummary)}</div>`;

  const sum = document.createElement("div");
  sum.style.cssText = `display:grid;grid-template-columns:repeat(${isThermal ? 2 : 4},1fr);gap:6px;background:#F2FAF5;border:1.2px solid #C59B27;border-radius:8px;padding:8px;margin-bottom:10px;text-align:center;`;
  const sumItems = [
    ["مجموع الديون", formatDinars(report.totalDebt), "#D9383A"],
    ["مجموع التسديد", formatDinars(report.totalPaid), "#0F7A46"],
    ["مجموع الباقي الكلي", formatDinars(report.totalRemaining), "#0A5C36"],
    ["عدد الأشخاص", String(report.peopleCount), "#0A5C36"],
  ];
  sumItems.forEach(([l, v, c]) => {
    const box = document.createElement("div");
    box.innerHTML = `<div style="font-size:10px;color:#5A6E63;">${l}</div><div style="font-size:${isThermal ? "11px" : "13px"};font-weight:800;color:${c};">${escapeHtml(v)}</div>`;
    sum.appendChild(box);
  });

  const table = document.createElement("table");
  table.className = isThermal ? "bt-print-table thermal" : "bt-print-table a4";
  const thead = document.createElement("thead");
  const trH = document.createElement("tr");
  headers.forEach((h) => {
    const th = document.createElement("th");
    th.textContent = h;
    trH.appendChild(th);
  });
  thead.appendChild(trH);

  const tbody = document.createElement("tbody");
  report.rows.forEach((r, idx) => {
    const tr = document.createElement("tr");
    if (idx % 2 === 1) tr.className = "alt";
    const cols = isThermal
      ? [
          [String(r.serial), ""],
          [`${r.personName}\n${r.dateText} ${r.timeText}\n${r.recorderText}`, "bold"],
          [r.opLabel, r.isDebt ? "debt" : (r.isPayment ? "paid" : "")],
          [r.debtText, r.debtNum !== 0 ? "debt" : ""],
          [r.payText, r.payNum !== 0 ? "paid" : ""],
          [r.remainingText, "bold"],
        ]
      : [
          [String(r.serial), ""],
          [r.personName, "bold"],
          [r.opLabel, r.isDebt ? "debt" : (r.isPayment ? "paid" : "")],
          [r.debtText, r.debtNum !== 0 ? "debt" : ""],
          [r.payText, r.payNum !== 0 ? "paid" : ""],
          [r.remainingText, r.remainingNum > 0 ? "debt" : "paid"],
          [r.dateText, ""],
          [r.timeText, ""],
          [r.recorderText, ""],
        ];
    cols.forEach(([txt, cls]) => {
      const td = document.createElement("td");
      if (cls) td.className = cls;
      td.style.whiteSpace = "pre-line";
      td.textContent = txt;
      tr.appendChild(td);
    });
    tbody.appendChild(tr);
  });

  const trTot = document.createElement("tr");
  trTot.className = "totals";
  const totCols = isThermal
    ? [
        ["∑", ""],
        [`المجاميع النهائية (${report.peopleCount})`, ""],
        [String(report.rows.length), ""],
        [formatDinars(report.totalDebt), "debt"],
        [formatDinars(report.totalPaid), "paid"],
        [formatDinars(report.totalRemaining), ""],
      ]
    : [
        ["∑", ""],
        ["المجاميع النهائية", ""],
        [`${report.rows.length} عملية`, ""],
        [formatDinars(report.totalDebt), "debt"],
        [formatDinars(report.totalPaid), "paid"],
        [formatDinars(report.totalRemaining), ""],
        ["—", ""],
        ["—", ""],
        [`عدد الأشخاص: ${report.peopleCount}`, ""],
      ];
  totCols.forEach(([txt, cls]) => {
    const td = document.createElement("td");
    if (cls) td.className = cls;
    td.textContent = txt;
    trTot.appendChild(td);
  });
  tbody.appendChild(trTot);

  table.append(thead, tbody);
  wrap.append(hdr, sum, table);
  return wrap;
}

export function downloadBackupExcel(report) {
  const xmlRow = (cells) =>
    `<Row>${cells.map(([val, style]) => `<Cell ss:StyleID="${style}"><Data ss:Type="String">${escapeXml(val)}</Data></Cell>`).join("")}</Row>`;

  const headers = ["التسلسل", "اسم الشخص", "نوع العملية", "مبلغ الدين", "مبلغ التسديد", "الباقي على الشخص بعد العملية", "التاريخ", "الوقت", "سجّله"];
  const bodyRows = report.rows.map((r, i) => {
    const alt = i % 2 === 1 ? "Alt" : "Normal";
    const dStyle = r.debtNum !== 0 ? (i % 2 === 1 ? "DebtAlt" : "Debt") : alt;
    const pStyle = r.payNum !== 0 ? (i % 2 === 1 ? "PaidAlt" : "Paid") : alt;
    const oStyle = r.isDebt ? (i % 2 === 1 ? "DebtAlt" : "Debt") : (r.isPayment ? (i % 2 === 1 ? "PaidAlt" : "Paid") : alt);
    return xmlRow([
      [String(r.serial), alt],
      [r.personName, alt],
      [r.opLabel, oStyle],
      [r.debtText, dStyle],
      [r.payText, pStyle],
      [r.remainingText, alt],
      [r.dateText, alt],
      [r.timeText, alt],
      [r.recorderText, alt],
    ]);
  }).join("");

  const xml = `<?xml version="1.0" encoding="UTF-8"?>
<?mso-application progid="Excel.Sheet"?>
<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet"
 xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">
 <Styles>
  <Style ss:ID="Title"><Font ss:Bold="1" ss:Size="14" ss:Color="#0A5C36"/><Alignment ss:Horizontal="Right" ss:Vertical="Center"/></Style>
  <Style ss:ID="Header"><Font ss:Bold="1" ss:Color="#FFFFFF"/><Interior ss:Color="#0A5C36" ss:Pattern="Solid"/><Alignment ss:Horizontal="Center" ss:Vertical="Center" ss:WrapText="1"/></Style>
  <Style ss:ID="Normal"><Alignment ss:Horizontal="Center" ss:Vertical="Center" ss:WrapText="1"/><Borders><Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#D4E4DA"/></Borders></Style>
  <Style ss:ID="Alt"><Interior ss:Color="#F2FAF5" ss:Pattern="Solid"/><Alignment ss:Horizontal="Center" ss:Vertical="Center" ss:WrapText="1"/></Style>
  <Style ss:ID="Debt"><Font ss:Bold="1" ss:Color="#D9383A"/><Alignment ss:Horizontal="Center" ss:Vertical="Center"/></Style>
  <Style ss:ID="DebtAlt"><Font ss:Bold="1" ss:Color="#D9383A"/><Interior ss:Color="#F2FAF5" ss:Pattern="Solid"/><Alignment ss:Horizontal="Center" ss:Vertical="Center"/></Style>
  <Style ss:ID="Paid"><Font ss:Bold="1" ss:Color="#0F7A46"/><Alignment ss:Horizontal="Center" ss:Vertical="Center"/></Style>
  <Style ss:ID="PaidAlt"><Font ss:Bold="1" ss:Color="#0F7A46"/><Interior ss:Color="#F2FAF5" ss:Pattern="Solid"/><Alignment ss:Horizontal="Center" ss:Vertical="Center"/></Style>
  <Style ss:ID="Total"><Font ss:Bold="1" ss:Color="#0A5C36"/><Interior ss:Color="#E7F5ED" ss:Pattern="Solid"/><Alignment ss:Horizontal="Center" ss:Vertical="Center"/></Style>
 </Styles>
 <Worksheet ss:Name="جدول الاحتياط">
  <Table>
   ${xmlRow([["سجل الديون — جدول الاحتياط", "Title"]])}
   ${xmlRow([[`تاريخ الإنشاء: ${report.generatedAtText} • ${report.filterSummary}`, "Title"]])}
   ${xmlRow([["مجموع الديون", "Total"], [formatDinars(report.totalDebt), "Debt"], ["مجموع التسديد", "Total"], [formatDinars(report.totalPaid), "Paid"], ["الباقي الكلي", "Total"], [formatDinars(report.totalRemaining), "Total"], ["عدد الأشخاص", "Total"], [String(report.peopleCount), "Total"]])}
   <Row></Row>
   ${xmlRow(headers.map((h) => [h, "Header"]))}
   ${bodyRows}
   ${xmlRow([["∑", "Total"], ["المجاميع النهائية", "Total"], [`${report.rows.length} عملية`, "Total"], [formatDinars(report.totalDebt), "Debt"], [formatDinars(report.totalPaid), "Paid"], [formatDinars(report.totalRemaining), "Total"], ["—", "Total"], ["—", "Total"], [`عدد الأشخاص: ${report.peopleCount}`, "Total"]])}
  </Table>
  <WorksheetOptions xmlns="urn:schemas-microsoft-com:office:excel"><DisplayRightToLeft/></WorksheetOptions>
 </Worksheet>
</Workbook>`;

  const blob = new Blob(["\uFEFF" + xml], { type: "application/vnd.ms-excel;charset=utf-8;" });
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = `سجل-الديون-${report.fileDateStamp}.xls`;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1500);
}

function loadScript(src) {
  return new Promise((resolve, reject) => {
    if (document.querySelector(`script[src="${src}"]`)) { resolve(); return; }
    const s = document.createElement("script");
    s.src = src;
    s.onload = resolve;
    s.onerror = reject;
    document.head.appendChild(s);
  });
}

export async function downloadBackupPdf(report, fallbackPrintFn) {
  const filename = `سجل-الديون-${report.fileDateStamp}.pdf`;
  try {
    await loadScript("https://cdnjs.cloudflare.com/ajax/libs/html2canvas/1.4.1/html2canvas.min.js");
    await loadScript("https://cdnjs.cloudflare.com/ajax/libs/jspdf/2.5.1/jspdf.umd.min.js");
    const { jsPDF } = window.jspdf;
    const pdf = new jsPDF({ orientation: "landscape", unit: "mm", format: "a4" });

    const stage = document.createElement("div");
    stage.style.cssText = "position:fixed;left:-9999px;top:0;width:1060px;background:#fff;direction:rtl;font-family:'Segoe UI',Tahoma,Arial,sans-serif;";
    document.body.appendChild(stage);

    const rowsPerFirstPage = 14;
    const rowsPerNextPage = 18;
    const slices = [];
    if (report.rows.length === 0) {
      slices.push({ rows: [], isFirst: true, isLast: true });
    } else {
      let i = 0;
      while (i < report.rows.length) {
        const isFirst = i === 0;
        const size = isFirst ? rowsPerFirstPage : rowsPerNextPage;
        const chunk = report.rows.slice(i, i + size);
        i += chunk.length;
        slices.push({ rows: chunk, isFirst, isLast: i >= report.rows.length });
      }
    }

    const totalPages = slices.length;
    for (let p = 0; p < totalPages; p++) {
      const slice = slices[p];
      stage.replaceChildren();
      const pageEl = document.createElement("div");
      pageEl.style.cssText = "width:1060px;min-height:730px;padding:24px 28px 36px;background:#fff;display:flex;flex-direction:column;justify-content:space-between;box-sizing:border-box;";
      const partialReport = { ...report, rows: slice.rows };
      const docContent = buildBackupPrintDocument(partialReport, "a4");
      if (!slice.isFirst) {
        docContent.children[0].remove();
        docContent.children[0].remove();
      }
      if (!slice.isLast) {
        const tbody = docContent.querySelector("tbody");
        if (tbody && tbody.lastElementChild) tbody.lastElementChild.remove();
      }
      const foot = document.createElement("div");
      foot.style.cssText = "display:flex;justify-content:space-between;font-size:11px;color:#5A6E63;padding-top:10px;border-top:1px solid #DCE7E0;";
      foot.innerHTML = `<span>سجل الديون • جدول الاحتياط</span><span>صفحة ${p + 1} من ${totalPages}</span>`;

      pageEl.append(docContent, foot);
      stage.appendChild(pageEl);

      const canvas = await window.html2canvas(pageEl, { scale: 2, backgroundColor: "#ffffff" });
      const imgData = canvas.toDataURL("image/jpeg", 0.95);
      if (p > 0) pdf.addPage("a4", "landscape");
      pdf.addImage(imgData, "JPEG", 0, 0, 297, 210);
    }

    stage.remove();
    pdf.save(filename);
  } catch (_) {
    fallbackPrintFn("a4", filename);
  }
}
