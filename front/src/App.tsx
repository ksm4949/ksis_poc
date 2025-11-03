import React, { useState } from "react";
import axios from "axios";

export default function App() {
  const [baseUrl, setBaseUrl] = useState("");
  const [postArea, setPostArea] = useState("");
  const [linkSelector, setLinkSelector] = useState("");
  const [maxPage, setMaxPage] = useState(1);

  const [links, setLinks] = useState<string[]>([]);
  const [fieldCandidates, setFieldCandidates] = useState<string[]>([]);
  const [mapping, setMapping] = useState<{ [key: string]: string }>({});
  const [data, setData] = useState<any[]>([]);

  // 1) 페이징 게시물 링크 추출
  const fetchLinksPaging = async () => {
    const res = await axios.post("http://localhost:8080/api/crawl/extract-links-paging", {
      baseUrl,
      postAreaSelector: postArea,
      linkSelector,
      maxPage: Number(maxPage),
    });
    setLinks(res.data);
  };

  // 2) 첫 상세 링크 필드 후보 분석
  const analyzeFirstLink = async () => {
    if (links.length === 0) return;
    const res = await axios.post("http://localhost:8080/api/crawl/analyze-detail", {
      url: links[0],
    });
    setFieldCandidates(res.data.fieldCandidates);
  };

  // 3) 모든 상세 링크 데이터 추출
  const extractData = async () => {
    const res = await axios.post("http://localhost:8080/api/crawl/extract-detail", {
      urls: links,
      fields: mapping,
    });
    setData(res.data);
  };

  return (
    <div style={{ padding: 20 }}>
      <h2>페이징 게시물 전체 크롤링</h2>

      <input
        placeholder="게시물 목록 기본 URL (예: https://.../list?page={page})"
        value={baseUrl}
        onChange={(e) => setBaseUrl(e.target.value)}
        style={{ width: "80%", marginBottom: 10 }}
      />
      <input
        placeholder="게시물 영역 선택자 (예: .board_list)"
        value={postArea}
        onChange={(e) => setPostArea(e.target.value)}
        style={{ width: "80%", marginBottom: 10 }}
      />
      <input
        placeholder="게시물 링크 선택자 (예: a.title_link)"
        value={linkSelector}
        onChange={(e) => setLinkSelector(e.target.value)}
        style={{ width: "80%", marginBottom: 10 }}
      />
      <input
        type="number"
        placeholder="최대 페이지 수"
        value={maxPage}
        onChange={(e) => setMaxPage(Number(e.target.value))}
        style={{ width: "80%", marginBottom: 10 }}
      />

      <button onClick={fetchLinksPaging}>1) 페이징 게시물 링크 추출</button>

      {links.length > 0 && (
        <div>
          <h3>게시물 링크 목록 ({links.length}개)</h3>
          <button onClick={analyzeFirstLink}>2) 첫 상세 링크 필드 후보 분석</button>
          <ul style={{ maxHeight: 200, overflow: "auto" }}>
            {links.map((l, i) => (
              <li key={i}>{l}</li>
            ))}
          </ul>
        </div>
      )}

      {fieldCandidates.length > 0 && (
        <div>
          <h3>필드 후보 선택</h3>
          <label>제목: </label>
          <select onChange={(e) => setMapping({ ...mapping, title: e.target.value })}>
            <option value="">선택</option>
            {fieldCandidates.map((f, i) => (
              <option key={i} value={f}>
                {f}
              </option>
            ))}
          </select>
          <br />
          <label>본문: </label>
          <select onChange={(e) => setMapping({ ...mapping, content: e.target.value })}>
            <option value="">선택</option>
            {fieldCandidates.map((f, i) => (
              <option key={i} value={f}>
                {f}
              </option>
            ))}
          </select>
          <br />
          <button onClick={extractData}>3) 모든 상세 링크 데이터 추출</button>
        </div>
      )}

      {data.length > 0 && (
        <div>
          <h3>크롤링 결과</h3>
          <table border={1}>
            <thead>
              <tr>
                {Object.keys(data[0]).map((key) => (
                  <th key={key}>{key}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {data.map((item, i) => (
                <tr key={i}>
                  {Object.keys(item).map((key) => (
                    <td key={key}>{item[key]}</td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}