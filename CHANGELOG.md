# Changelog

All notable changes to Stash Android Player are documented here.

When bumping `versionName`, add a new section for the release version and summarize the changes since the previous version. The public release workflow uses the matching section for GitHub Release notes.

## [Unreleased]

## [1.17.7] - 2026-12-30

- **English** Fixed disabled library scan buttons when an idle Stash server returns a null job queue. Active jobs and failed queue checks still block duplicate scans.
- **한국어** 서버에 대기 중인 작업이 없어도 라이브러리 스캔 버튼이 비활성화되던 문제를 수정했습니다. 진행 중인 작업이 있거나 작업 큐를 확인할 수 없을 때는 중복 스캔을 계속 차단합니다.
- **简体中文** 修复了服务器没有待处理任务时媒体库扫描按钮仍不可用的问题。已有任务或无法查询任务队列时，仍会阻止重复扫描。
- **繁體中文** 修正伺服器沒有待處理工作時媒體庫掃描按鈕仍無法使用的問題。已有工作或無法查詢工作佇列時，仍會防止重複掃描。

## [1.17.6] - 2026-12-29

- **English** Name playlist copies and preview the video and time you’ll resume. Saved lists now show the right thumbnail, and queued videos have a checkmark. Album and photo search have separate history, suggestions and previews. Expand photo details in place. Open server settings directly from Home, find display size by searching for font size, and use compact playback and Shorts settings. Controls now use the prototype’s Lucide icons.
- **한국어** 재생목록을 저장할 때 이름과 이어볼 영상·시간을 확인할 수 있습니다. 보관함에는 이어볼 영상의 썸네일이 표시되고 대기열에 추가한 영상에는 체크 표시가 남습니다. 앨범과 사진 검색 기록을 분리하고 추천어와 결과 미리보기를 추가했습니다. 사진 정보는 카드에서 펼쳐 볼 수 있습니다. 홈에서 서버 설정을 바로 열고 ‘글자 크기’로 UI 배율을 찾을 수 있습니다. 재생·쇼츠 설정을 하단 시트로 정리하고 아이콘을 시안의 Lucide 아이콘으로 통일했습니다.
- **简体中文** 保存播放列表时可命名并确认续播视频和时间。已保存的列表显示续播视频的缩略图，已加入队列的视频显示勾选标记。相册和照片各有独立的搜索记录、建议和预览。可在卡片内展开照片信息，从首页直达服务器设置，搜索“字体大小”找到界面缩放。播放和短视频设置改用底部面板，图标统一为原型中的 Lucide 图标。
- **繁體中文** 儲存播放清單時可命名並確認續播影片和時間。已儲存的清單顯示續播影片的縮圖，已加入佇列的影片顯示勾選標記。相簿和相片各有獨立的搜尋記錄、建議和預覽。可在卡片內展開相片資訊，從首頁直達伺服器設定，搜尋「字體大小」找到介面縮放。播放和短影音設定改用底部面板，圖示統一為原型中的 Lucide 圖示。

## [1.17.5] - 2026-12-29

- **English** Tap anywhere on the seek bar to jump to that position. Play Next advances immediately, even when locked or in PiP. Back hides visible controls on the watch page and exits the player in landscape fullscreen. Explore cards again offer one-tap favorites, Watch Later and queue actions, two-line titles and up to three tags.
- **한국어** 재생 바를 누른 위치로 바로 이동합니다. 다음 영상은 잠금 상태와 PiP에서도 대기 없이 재생됩니다. 뒤로 가기를 누르면 일반 시청 화면에서는 보이는 조작부를 먼저 숨기고, 가로 전체화면에서는 플레이어를 나갑니다. 탐색 카드에 즐겨찾기·나중에 보기·대기열 바로가기와 두 줄 제목, 최대 세 개의 태그를 복구했습니다.
- **简体中文** 点按进度条即可跳到对应位置。锁定播放器或使用画中画时也会立即播放下一部视频。在观看页按返回键会先隐藏控制栏，横屏全屏时会退出播放器。浏览卡片恢复了一键收藏、稍后观看和队列操作，并可显示两行标题和最多三个标签。
- **繁體中文** 點按進度條即可跳到對應位置。鎖定播放器或使用子母畫面時也會立即播放下一部影片。在觀看頁按返回鍵會先隱藏控制列，橫向全螢幕時會離開播放器。瀏覽卡片恢復了一鍵收藏、稍後觀看和佇列操作，並可顯示兩行標題和最多三個標籤。

## [1.17.4] - 2026-12-29

- **English** The player prepares seek thumbnails before you drag and reuses them across seeks.
- **한국어** 재생 화면에서 장면 미리보기를 미리 불러와 짧게 드래그해도 해당 장면을 더 빨리 볼 수 있습니다.
- **简体中文** 播放器会提前加载预览图，拖动进度条时能更快看到对应画面。
- **繁體中文** 播放器會提前載入預覽圖，拖曳進度列時能更快看到對應畫面。

## [1.17.3] - 2026-12-28

- **English** Seeking no longer shows an undo message. Fullscreen controls now extend to the bottom edge without a gap.
- **한국어** 영상 탐색 후 뜨던 이동 취소 알림을 없앴습니다. 전체화면에서 하단 조작부와 화면 끝 사이의 빈 공간을 제거했습니다.
- **简体中文** 调整播放进度后不再显示撤销提示。全屏播放时，底部控制栏紧贴屏幕下边缘，不再留白。
- **繁體中文** 調整播放進度後不再顯示復原提示。全螢幕播放時，底部控制列緊貼螢幕下緣，不再留白。

## [1.17.2] - 2026-12-28

- **English** Centered the video information close button and the photo details button. Library scan and saved filter actions stack when labels need more room. Photo viewer tools and ratings stay readable in light mode.
- **한국어** 영상 정보의 닫기 버튼과 사진 정보 버튼 글자를 가운데에 맞췄습니다. 화면이 좁거나 글자가 크면 라이브러리 스캔과 필터 저장 버튼이 위아래로 배치됩니다. 라이트 모드에서도 사진 뷰어 도구와 평점을 선명하게 볼 수 있습니다.
- **简体中文** 视频信息中的关闭按钮和照片信息按钮文字已居中。空间不足时，媒体库扫描和筛选条件保存按钮会改为上下排列。浅色模式下，照片查看器的工具和评分也清晰可见。
- **繁體中文** 影片資訊中的關閉按鈕和相片資訊按鈕文字已置中。空間不足時，媒體庫掃描和篩選條件儲存按鈕會改為上下排列。淺色模式下，相片檢視器的工具和評分也清晰可見。

## [1.17.1] - 2026-12-28

- **English** Centered text in settings, filters and badges, and corrected the Chinese stream labels. The app icon now matches the home screen’s play symbol and supports Android themed icons.
- **한국어** 설정 선택지와 필터, 배지의 글자를 가운데로 맞추고 중국어 스트림 옵션의 번역을 바로잡았습니다. 앱 아이콘은 홈 화면의 재생 기호로 바뀌었으며 Android 테마 아이콘을 지원합니다.
- **简体中文** 设置选项、筛选标签和徽标的文字已居中对齐，并修正了默认视频流选项的中文翻译。应用图标改用首页的播放标志，并支持 Android 主题图标。
- **繁體中文** 設定選項、篩選標籤和徽章的文字已置中對齊，並修正了預設串流選項的中文翻譯。應用程式圖示改用首頁的播放標誌，並支援 Android 主題圖示。

## [1.17.0] - 2026-12-28

- **English** The new MIUIX screens keep each tab’s location. Open a playlist in fullscreen, queue a video next, zoom and pan, or keep watching in the mini player. Feedback appears at the bottom.
- **English** Search settings, adjust grid density, hide completed videos and keep moving past photo 60. Sign-in details migrate to encrypted device storage. Android 17 requests local network access for local servers.
- **English** Album details use the same text size as settings rows. In fullscreen, undo and other messages appear below the playback controls. On short screens the controls make room for subtitles. Long timestamps leave space to drag the seek bar even with larger text.
- **English** After a seek, audio waits for the new video frame on screen. Pausing while seeking no longer leaves the video black on some devices. Seeking into the final VTT or SRT caption now shows it until it ends. Switching streams preserves a pause. The speed menu includes a shortcut to the press-and-hold setting.
- **English** Consecutive Play Next actions keep the right order. Undo preserves newer saves. Fixed duplicate delete and scan requests, search position restoration, and stale photos after an album changes.
- **English** Interrupted updates keep the previous download. If space runs out, the app explains what to fix before retrying.
- **English** Sheets, dialogs and menus follow the app’s language and scale. Settings search accepts Korean text still being composed. Larger text fits better on the bottom tabs, filter sheets and Shorts retry screen.
- **English** Fixed a crash when choosing a language in the app and a memory issue when opening Shorts from the mini player. Changing a server address asks before reusing an existing key.
- **English** Switching videos frees the previous player sooner and reuses server connections. The current playlist position stays visible with large text.
- **English** The fullscreen playlist keeps neighboring videos in view and closes with a downward swipe on its header. Portrait video quality, media controls, picture-in-picture and the mini player above the keyboard now work more consistently.
- **한국어** MIUIX 화면에서 탭별 탐색 위치를 유지합니다. 전체화면 재생목록, 다음에 재생, 정밀 탐색, 확대·이동과 미니 플레이어를 연결하고 작업 결과는 하단에 표시합니다.
- **한국어** 설정 검색, 격자 열 수 조절, 시청 완료 숨기기와 사진 60장 이후 연속 감상을 개선했습니다. 기존 로그인 정보를 기기에서 암호화하고 Android 17에서 로컬 서버 연결 시 네트워크 권한을 요청합니다.
- **한국어** 앨범 정보의 글자 크기를 설정 목록과 맞췄습니다. 전체화면에서 실행 취소와 알림을 재생 버튼 아래에 표시합니다. 화면 높이가 낮으면 자막을 가리지 않도록 버튼을 옮깁니다. 글자를 키워도 긴 재생 시간이 탐색 막대를 가리지 않습니다.
- **한국어** 탐색 후 새 영상 프레임이 보일 때까지 소리가 먼저 나가지 않도록 했습니다. 탐색과 동시에 일시정지하면 간혹 화면이 검게 남던 문제를 고쳤습니다. VTT·SRT의 마지막 자막 구간으로 이동해도 해당 자막이 표시됩니다. 재생 소스를 바꿔도 일시정지를 유지하며 배속 메뉴에서 길게 누르기 설정을 열 수 있습니다.
- **한국어** ‘다음에 재생’을 연이어 눌러도 마지막으로 고른 영상이 먼저 나옵니다. 실행 취소가 새로 저장한 항목을 지우는 문제와 중복 삭제·스캔 요청, 검색 위치 복원 오류, 앨범 변경 뒤 지운 사진이 남는 문제를 수정했습니다.
- **한국어** 업데이트가 끊겨도 이전에 받은 파일을 유지합니다. 저장 공간이 부족하면 공간 확보 후 다시 시도할 수 있도록 안내합니다.
- **한국어** 하단 시트와 대화상자, 메뉴에도 앱 언어와 배율을 적용합니다. 한글 입력 중에도 설정 검색을 바로 실행할 수 있습니다. 글자를 키웠을 때 하단 탭과 필터 제목이 잘리고 쇼츠 재시도 버튼이 제목과 겹치던 문제를 고쳤습니다.
- **한국어** 앱 언어를 직접 지정했을 때 실행이 중단되거나 메모리가 적은 기기에서 미니 플레이어를 보다가 쇼츠로 전환하면 앱이 종료되던 문제를 수정했습니다. 서버 주소를 바꿀 때 기존 키를 다시 사용해도 되는지 확인합니다.
- **한국어** 영상을 바꿀 때 이전 재생기를 더 빨리 정리하고 서버 연결을 재사용합니다. 글자를 크게 설정해도 재생목록 순번이 잘리지 않습니다.
- **한국어** 전체화면 재생목록에서 현재 영상 앞뒤를 함께 보여 주고 제목을 아래로 끌면 목록이 닫힙니다. 세로 영상의 화질 표시와 미디어 키 동작을 바로잡고, 화면 속 화면에 하단 탭이 남거나 키보드가 미니 플레이어를 가리던 문제를 고쳤습니다.
- **简体中文** 新的 MIUIX 界面保留各标签页的浏览位置。全屏播放列表、下一部播放、精细定位、缩放平移和迷你播放器可连续使用，操作结果显示在底部。
- **简体中文** 可搜索设置、调整网格列数、隐藏已看完的视频并连续浏览超过 60 张照片。已有登录信息会迁移到设备加密存储。在 Android 17 上连接本地服务器时会请求本地网络权限。
- **简体中文** 相册详情的字号与设置列表一致。全屏播放时，撤销和其他提示显示在播放控件下方。屏幕高度不足时，播放控件会自动调整位置以免遮挡字幕。放大文字后，较长的时间显示也会为进度条留出拖动空间。
- **简体中文** 跳转后，声音会等新画面出现再播放。修复了跳转时同时暂停偶尔导致画面变黑的问题。跳转到 VTT 或 SRT 的最后一条字幕中间也能正常显示字幕。切换播放源时会保留暂停状态，也可从倍速菜单直接进入长按设置。
- **简体中文** 连续选择“下一部播放”时，最后选择的视频会排在最前。撤销不会删除新保存的内容。修复了重复删除和扫描、搜索位置恢复错误以及相册更新后仍显示已删除照片的问题。
- **简体中文** 更新下载中断时会保留之前下载的文件。空间不足时会提示清理后重试。
- **简体中文** 底部面板、对话框和菜单会沿用应用的语言和缩放设置。输入韩文时可直接搜索设置。修复了大字体下底部标签和筛选标题被截断、短片重试按钮遮挡标题的问题。
- **简体中文** 修复了指定应用语言后启动失败，以及内存较小的设备从迷你播放器切换到短片时应用退出的问题。更改服务器地址时会先询问是否继续使用已有密钥。
- **简体中文** 切换视频时会更快释放上一个播放器并复用服务器连接。放大字体后也能看清播放列表中的当前位置。
- **简体中文** 全屏播放列表同时显示当前视频及其相邻视频，下拉标题即可关闭。修正了竖屏视频的分辨率和媒体按键操作，解决了画中画保留底部标签、键盘遮挡迷你播放器的问题。
- **繁體中文** 新的 MIUIX 介面保留各分頁的瀏覽位置。全螢幕播放清單、接著播放、精細定位、縮放平移和迷你播放器可連續使用，操作結果顯示在底部。
- **繁體中文** 可搜尋設定、調整格線欄數、隱藏已看完的影片並連續瀏覽超過 60 張照片。已有登入資訊會移到裝置加密儲存空間。在 Android 17 上連線至本機伺服器時會要求區域網路權限。
- **繁體中文** 相簿詳細資料的字級與設定清單一致。全螢幕播放時，復原和其他提示會顯示在播放控制項下方。螢幕高度不足時，播放控制項會自動調整位置，避免遮住字幕。放大文字後，較長的時間顯示也會為進度條保留拖曳空間。
- **繁體中文** 跳轉後，聲音會等新畫面出現再播放。修正跳轉時同時暫停偶爾導致畫面變黑的問題。跳轉至 VTT 或 SRT 的最後一則字幕中間也能正常顯示字幕。切換播放來源時會保留暫停狀態，也可從倍速選單直接開啟長按設定。
- **繁體中文** 連續選擇「接著播放」時，最後選擇的影片會排在最前。復原不會刪除新儲存的項目。修正重複刪除與掃描、搜尋位置還原錯誤，以及相簿更新後仍顯示已刪除照片的問題。
- **繁體中文** 更新下載中斷時會保留先前下載的檔案。空間不足時會提示清理後重試。
- **繁體中文** 底部面板、對話框及選單會沿用應用程式的語言和縮放設定。輸入韓文時可直接搜尋設定。修正大字級下底部分頁和篩選標題遭截斷、短片重試按鈕遮住標題的問題。
- **繁體中文** 修正指定應用程式語言後無法啟動，以及記憶體較少的裝置從迷你播放器切換至短片時應用程式關閉的問題。變更伺服器位址時會先詢問是否沿用現有金鑰。
- **繁體中文** 切換影片時會更快釋放上一個播放器並重複使用伺服器連線。放大字體後也能看清播放清單中的目前位置。
- **繁體中文** 全螢幕播放清單同時顯示目前影片及前後影片，下拉標題即可關閉。修正直向影片的解析度和媒體按鍵操作，解決子母畫面保留底部分頁、鍵盤遮住迷你播放器的問題。

## [1.16.2] - 2026-12-27

- **English** You can now install the recovery update from the in-app update check in 1.16.1. Version 1.16.2 restores the original screens and behavior of 1.15.2 and is identical to 1.15.3 except for the version number. Some temporary playlists created in 1.16.x may reset or no longer appear.
- **한국어** 1.16.1에서 앱 내 업데이트 확인으로 복구판을 설치할 수 있습니다. 1.16.2는 1.15.2의 원래 화면과 동작을 복원한 1.15.3과 버전 번호만 다릅니다. 1.16.x에서 만든 일부 임시 재생목록은 초기화되거나 보이지 않을 수 있습니다.
- **简体中文** 现在可以在 1.16.1 应用内检查更新并安装修复版。1.16.2 恢复了 1.15.2 原有的界面和功能，与 1.15.3 仅版本号不同。在 1.16.x 中创建的部分临时播放列表可能会重置或无法显示。
- **繁體中文** 現在可以在 1.16.1 應用程式內檢查更新並安裝修復版。1.16.2 還原了 1.15.2 原有的介面和功能，與 1.15.3 僅版本號不同。在 1.16.x 建立的部分暫存播放清單可能會重設或無法顯示。

## [1.15.3] - 2026-12-27

- **English** This recovery update restores the screens and behavior of 1.15.2. If you use 1.16.x, the in-app update check will not offer 1.15.3. Download the APK from this release and install it over your existing app without uninstalling it. Some temporary playlists created in 1.16.x may reset or no longer appear.
- **한국어** 1.15.2의 화면과 동작으로 복구하는 업데이트입니다. 1.16.x에서는 앱 내 업데이트 확인 시 1.15.3이 표시되지 않습니다. 기존 앱을 삭제하지 말고 이 릴리스의 APK를 직접 받아 덮어 설치하세요. 1.16.x에서 만든 일부 임시 재생목록은 초기화되거나 보이지 않을 수 있습니다.
- **简体中文** 此修复版本恢复了 1.15.2 的界面和功能。1.16.x 的应用内更新检查不会提示安装 1.15.3。请直接下载本次发布的 APK 并覆盖安装，无需卸载现有应用。 在 1.16.x 中创建的部分临时播放列表可能会重置或无法显示。
- **繁體中文** 此修復版本還原了 1.15.2 的介面和功能。1.16.x 的應用程式內更新檢查不會提示安裝 1.15.3。請直接下載本次發行的 APK 並覆蓋安裝，無需移除現有應用程式。 在 1.16.x 建立的部分暫存播放清單可能會重設或無法顯示。

## [1.16.1] - 2026-12-27

- English: Updated the Android interface with MIUIX. Search settings and jump straight to the relevant control. Explore videos and galleries with suggestions, adjustable grids and fast scrolling. Keep selections across pages, play selected videos only or hide completed videos.
- English: Keep watching in the mini player. Drag up from the timeline for fine seeking, undo large jumps, zoom and pan, save from fullscreen or play a video next. The next video has a cancellable countdown. Removing a playlist entry can be undone. Server deletion still uses your existing confirmation preference.
- English: Browse photos across page boundaries with a filmstrip, chapter jumps and slideshow timings. View upcoming Shorts and recommendation history. Fixed duplicate watch outcomes and repeated double-tap likes.
- 한국어: MIUIX로 화면을 개편했습니다. 설정에서 원하는 항목을 검색해 바로 이동할 수 있습니다. 탐색과 갤러리에 검색 제안과 열 수 조절, 빠른 스크롤을 추가했습니다. 여러 페이지에서 선택한 영상만 재생하거나 시청을 마친 영상을 숨길 수 있습니다.
- 한국어: 미니 플레이어로 영상을 보면서 탐색할 수 있습니다. 진행 막대를 위로 끌어 정밀하게 이동하고, 큰 이동은 취소할 수 있습니다. 화면 확대와 이동, 전체화면 빠른 저장, 다음에 재생, 다음 편 예고와 취소를 추가했습니다. 재생목록에서 뺀 항목은 되돌릴 수 있습니다. 서버 원본 삭제는 기존 확인 생략 설정을 따릅니다.
- 한국어: 사진을 다음 페이지까지 이어 보고 작은 사진 띠와 챕터로 이동하거나 슬라이드 간격을 바꿀 수 있습니다. 쇼츠에서는 다음 영상과 추천 학습 기록을 확인할 수 있습니다. 시청 결과 중복 기록과 더블 탭으로 좋아요를 해제할 때의 오류를 수정했습니다.
- 简体中文：采用 MIUIX 更新界面。搜索设置可直接定位到对应选项。视频和图库支持搜索建议、网格列数调整和快速滚动。跨页保留选择，可只播放选中的视频或隐藏已看完的视频。
- 简体中文：可用迷你播放器边看边浏览。向上拖动进度条可精细定位，大幅跳转后可撤消。新增画面缩放和平移、全屏快速收藏、下一项播放及可取消的倒计时。从播放列表移除的项目可恢复，服务器删除仍遵循现有确认设置。
- 简体中文：照片支持跨页连续浏览、缩略图条、章节跳转和幻灯片间隔设置。可查看短视频队列和推荐学习记录。修复重复记录观看结果和连续双击切换点赞的问题。
- 繁體中文：以 MIUIX 更新介面。搜尋設定可直接前往對應選項。影片和圖庫支援搜尋建議、調整格線欄數和快速捲動。跨頁保留選取項目，可只播放選取的影片或隱藏已看完的影片。
- 繁體中文：可用迷你播放器邊看邊瀏覽。向上拖曳進度列可精細定位，大幅跳轉後可復原。新增畫面縮放與平移、全螢幕快速收藏、下一部播放及可取消的倒數計時。從播放清單移除的項目可復原，伺服器刪除仍沿用目前的確認設定。
- 繁體中文：照片支援跨頁連續瀏覽、縮圖列、章節跳轉及幻燈片間隔設定。可查看短片佇列和推薦學習記錄。修正重複記錄觀看結果和連續點兩下切換喜歡的問題。

## [1.15.2] - 2026-12-22

- English: Fixed double counting of watch time and improved resume and play count syncing. Seeking now waits for playback confirmation before ending recovery. Shorts respects pause and background playback settings during preloading.
- English: Separated favorites, watch history, queues and recommendations by server and account. Existing local records stay with the account configured at upgrade. Playback credentials are limited to the Stash origin. Server settings are excluded from Android backups and device transfers.
- 한국어: 시청 시간이 중복 집계되는 문제를 수정하고 이어보기와 재생 횟수 동기화를 개선했습니다. 탐색 후 실제 재생을 확인할 때까지 복구 감시를 유지합니다. 쇼츠가 다음 영상을 미리 불러올 때도 일시정지 상태와 백그라운드 재생 설정을 지킵니다.
- 한국어: 즐겨찾기, 시청 기록, 대기열, 추천 데이터를 서버와 계정별로 분리했습니다. 기존 기록은 업데이트 시 설정된 계정에 연결됩니다. 재생 인증정보는 해당 Stash 서버로만 보내며 서버 설정은 Android 백업과 기기 이전에서 제외합니다.
- 简体中文：修复观看时长重复累计的问题，改进续播和播放次数同步。跳转后会等待播放确认再结束恢复检测。短视频预加载时会保留暂停状态并遵循后台播放设置。
- 简体中文：按服务器和账号分开保存收藏、观看记录、队列和推荐数据。已有记录归入更新时配置的账号。播放凭据仅发送到对应的 Stash 来源。Android 备份和设备迁移不再包含服务器设置。
- 繁體中文：修正觀看時長重複累計的問題，改善續播和播放次數同步。跳轉後會等待播放確認再結束復原偵測。短影片預載時會保留暫停狀態並遵循背景播放設定。
- 繁體中文：依伺服器與帳號分開儲存收藏、觀看紀錄、佇列與推薦資料。既有紀錄歸入更新時設定的帳號。播放憑證僅傳送至對應的 Stash 來源。Android 備份與裝置移轉不再包含伺服器設定。

## [1.15.1] - 2026-12-21

- English: Fixed video freezing while audio continued after a seek in MPEG-TS videos with widely spaced keyframes. Dragging now updates the preview and seeks once on release. Double-tap still moves by 10 seconds.
- 한국어: 키프레임 간격이 긴 MPEG-TS 영상에서 탐색 후 소리만 나오고 화면이 멈추던 문제를 수정했습니다. 드래그 중에는 미리보기만 갱신하고 손을 떼면 선택한 위치로 한 번 이동합니다. 두 번 탭하면 기존처럼 10초씩 이동합니다.
- 简体中文：修复了关键帧间隔较长的 MPEG-TS 视频在跳转后画面停住、声音继续播放的问题。拖动时仅更新预览，松手后再跳转到所选位置。双击仍可前进或后退 10 秒。
- 繁體中文：修正關鍵影格間隔較長的 MPEG-TS 影片在跳轉後畫面停住、聲音持續播放的問題。拖曳時只更新預覽，放開後再跳轉到選定位置。點兩下仍可前進或倒退 10 秒。

## [1.15.0] - 2026-12-08

- English: Set how many seconds to skip at the beginning of a video from the seconds button beside screen rotation. The default is 0; saved resume positions still take priority.
- 한국어: 화면 회전 버튼 옆에서 인트로를 건너뛸 초를 설정할 수 있습니다. 기본값은 0초이며, 이어보기 위치는 그대로 유지됩니다.
- 简体中文：可通过屏幕旋转按钮旁的秒数按钮设置跳过片头的时长。默认为 0 秒，继续播放位置优先。
- 繁體中文：可透過螢幕旋轉按鈕旁的秒數按鈕設定跳過片頭的時長。預設為 0 秒，接續播放的位置優先。

## [1.14.3] - 2026-11-28

- English: Random sort now works with Favorites only in Explore.
- 한국어: 탐색에서 즐겨찾기만 보기와 무작위 정렬을 함께 사용할 수 있습니다.
- 简体中文：探索页仅显示收藏时也可以随机排序。
- 繁體中文：探索頁僅顯示收藏時也可以隨機排序。

## [1.14.2] - 2026-11-28

- English: Shuffle playback now picks a fresh order rather than sorting by video ID. Resuming a saved queue still keeps its saved order.
- 한국어: 섞은 순서 재생을 시작할 때 영상 ID에 고정된 순서 대신 새로 무작위로 섞습니다. 저장된 대기열을 이어볼 때는 저장된 순서를 유지합니다.
- 简体中文：随机播放会重新打乱顺序，而不是按视频 ID 固定排序。继续已保存的队列时保留原顺序。
- 繁體中文：隨機播放會重新打亂順序，而不是依影片 ID 固定排序。繼續已儲存的佇列時保留原順序。

## [1.14.1] - 2026-11-25

- English: Turn off Resume video playback in Settings → Playback to start videos from the beginning without clearing watch progress.
- 한국어: 설정 → 재생에서 영상 이어보기를 끄면 시청 기록은 유지하고 영상을 처음부터 재생할 수 있습니다.
- 简体中文：在设置 → 播放中关闭继续播放视频，从头播放而不清除观看进度。
- 繁體中文：在設定 → 播放中關閉繼續播放影片，從頭播放而不清除觀看進度。

## [1.14.0] - 2026-11-23

- English: Save up to 10 full playback queues and resume each from the Queue tab without opening another screen. Back out of fullscreen with one edge swipe. The search box shows the latest 50 searches plus favorites, which are not counted toward the limit.
- 한국어: 재생 대기열 전체를 최대 10개까지 저장하고, 별도 화면 없이 재생 대기열 탭에서 바로 이어 볼 수 있습니다. 전체화면에서 가장자리 스와이프 한 번으로 뒤로 갈 수 있습니다. 검색창에 최근 검색어 50개와 별도 한도 없이 즐겨찾기한 검색어를 표시합니다.
- 简体中文：最多保存 10 个完整播放队列，直接从队列选项卡继续播放，无需打开其他页面。全屏下从边缘滑动一次即可返回。搜索框显示最近 50 条搜索词，收藏不计入上限。
- 繁體中文：最多儲存 10 個完整播放佇列，直接從佇列分頁繼續播放，無須開啟其他畫面。全螢幕下從邊緣滑動一次即可返回。搜尋框顯示最近 50 筆搜尋詞，收藏不計入上限。

## [1.13.3] - 2026-11-15

- English: Delete from the confirmation dialog without an extra acknowledgement checkbox. Original videos/funscripts and generated files are checked by default. Add an off-by-default Interface option to skip the dialog and delete immediately, including original files. File deletion is irreversible; uncheck original-file deletion in the dialog to keep originals.
- 한국어: 삭제 팝업의 별도 확인 체크를 없애고 원본 영상·funscript와 생성된 보조 파일 삭제를 기본 체크합니다. 인터페이스 설정에 기본값이 꺼진 팝업 생략 옵션을 추가했으며, 켜면 원본 파일까지 즉시 삭제합니다. 파일 삭제는 되돌릴 수 없으며, 원본을 보존하려면 팝업에서 원본 파일 삭제를 해제하세요.
- 简体中文：删除弹窗无需额外确认勾选，默认勾选删除原始视频、funscript 和生成的辅助文件。在界面设置中添加默认关闭的跳过确认选项，开启后立即删除，包括原始文件。文件删除不可撤销；如需保留原始文件，请在弹窗中取消勾选原始文件删除。
- 繁體中文：刪除視窗無須額外確認勾選，預設勾選刪除原始影片、funscript 和產生的輔助檔案。在介面設定中新增預設關閉的略過確認選項，啟用後立即刪除，包括原始檔案。檔案刪除無法復原；若要保留原始檔案，請在視窗中取消勾選原始檔案刪除。

## [1.13.2] - 2026-10-22

- English: Fix scan-folder favorites and selective scans for server-relative library paths such as `data/...`, preserving the exact server path. Show an outlined/filled star next to the picker favorite action.
- 한국어: `data/...`처럼 서버 상대 경로를 사용하는 폴더의 즐겨찾기 저장·조회 및 선택 스캔을 수정하고 서버 경로를 그대로 유지합니다. 폴더 선택 화면의 즐겨찾기 동작에 빈 별·채운 별을 표시합니다.
- 简体中文：修复 `data/...` 等服务器相对路径的扫描文件夹收藏及选择性扫描，保留原始服务器路径，并在选择器收藏操作旁显示空心或实心星标。
- 繁體中文：修正 `data/...` 等伺服器相對路徑的掃描資料夾收藏及選擇性掃描，保留原始伺服器路徑，並在選擇器收藏操作旁顯示空心或實心星號。

## [1.13.1] - 2026-10-21

- English: Fix Google Play links on Home and Settings, plus release/support links, when an explicit app language is selected. Open external URLs directly with the task flag required by the localized Android context; keep localized errors for unavailable or blocked handlers.
- 한국어: 앱 언어를 직접 선택했을 때 홈·설정의 Google Play 및 릴리즈·지원 링크가 열리지 않는 문제를 수정했습니다. 언어 설정용 Android 컨텍스트에 필요한 태스크 플래그로 외부 URL을 열고, 처리 앱이 없거나 실행이 차단된 경우에만 기존 오류를 표시합니다.
- 简体中文：修复手动选择应用语言后首页、设置中的 Google Play 及发布和支持链接无法打开的问题。使用本地化 Android 上下文所需的任务标志直接打开外部网址，仅在无可用处理应用或启动被阻止时显示原有错误。
- 繁體中文：修正手動選擇應用程式語言後首頁、設定中的 Google Play 及版本和支援連結無法開啟的問題。使用本地化 Android 情境所需的工作旗標直接開啟外部網址，僅在無可用處理程式或啟動遭封鎖時顯示原有錯誤。

## [1.13.0] - 2026-10-21

- English: Save frequently scanned folders as favorites in the folder picker, then scan one directly from the server scan settings without reopening the picker. Favorites stay scoped to the saved server/auth profile; invalid paths and duplicate submissions are blocked.
- 한국어: 폴더 선택 화면에서 자주 스캔하는 폴더를 즐겨찾기로 저장하고 서버 스캔 설정 목록에서 바로 스캔할 수 있습니다. 즐겨찾기는 서버·인증 프로필별로 보관하며 잘못된 경로와 중복 요청을 차단합니다.
- 简体中文：在文件夹选择器中收藏常用扫描文件夹，然后直接从服务器扫描设置列表启动扫描，无需重新打开选择器。收藏按服务器及认证配置分别保存，并阻止无效路径和重复提交。
- 繁體中文：在資料夾選擇器中收藏常用掃描資料夾，即可直接從伺服器掃描設定清單啟動掃描，無須重新開啟選擇器。收藏依伺服器及驗證設定分別儲存，並阻擋無效路徑與重複提交。

- English: Add a transparent Google Play cross-promotion for another app from the same developer in Settings and, from the fifth process launch, at the top of Home. Dismissing Home permanently hides that card without removing Settings access.
- 한국어: 설정에 같은 개발자의 다른 앱을 소개하는 Google Play 카드를 추가하고, 다섯 번째 프로세스 실행부터 홈 최상단에도 표시합니다. 홈에서 닫으면 다시 표시하지 않으며 설정 카드는 유지됩니다.
- 简体中文：在设置中添加同一开发者另一款应用的 Google Play 推广卡，并从第五次进程启动起在首页顶部显示。关闭后首页不再显示，设置入口保留。
- 繁體中文：在設定中新增同一開發者另一款應用程式的 Google Play 推廣卡，並從第五次程序啟動起顯示於首頁頂端。關閉後首頁不再顯示，設定入口保留。

## [1.12.2] - 2026-10-04

### English

- Show cropped Stash sprite thumbnails while scrubbing the timeline or seeking by drag in watch-page and fullscreen playback, with time-only fallback when previews are unavailable.

### 한국어

- 시청 페이지와 전체화면에서 타임라인 또는 드래그 탐색 중 Stash 스프라이트 썸네일을 표시하며, 미리보기가 없으면 시간 정보를 유지합니다.

### 简体中文

- 在观看页和全屏播放中拖动时间轴或滑动定位时显示 Stash 精灵图缩略图；预览不可用时保留时间信息。

### 繁體中文

- 在觀看頁及全螢幕播放中拖曳時間軸或滑動定位時顯示 Stash 精靈圖縮圖；預覽無法使用時保留時間資訊。

## [1.12.1] - 2026-10-02

### English

- Fixed Explore Show/Hide search and filters availability in portrait and landscape; the chosen state is preserved across rotation.

### 한국어

- 세로·가로 화면 모두에서 탐색 검색·필터 표시/숨기기를 사용할 수 있도록 수정하고, 회전 후에도 선택한 상태를 유지합니다.

### 简体中文

- 修复了探索页在竖屏和横屏下显示/隐藏搜索与筛选控件的问题，并在旋转后保留所选状态。

### 繁體中文

- 修正探索頁在直向及橫向畫面顯示/隱藏搜尋與篩選控制項的問題，並在旋轉後保留所選狀態。

## [1.12.0] - 2026-09-27

### English

- Added an optional fallback Stash server URL that is used when the preferred LAN server cannot be reached.

### 한국어

- 기본 LAN 서버에 연결할 수 없을 때 사용하는 선택형 대체 Stash 서버 주소를 추가했습니다.

### 简体中文

- 添加了可选的备用 Stash 服务器 URL，在首选局域网服务器无法连接时使用。

### 繁體中文

- 新增選用的備用 Stash 伺服器 URL，當偏好的區域網路伺服器無法連線時使用。

## [1.11.2] - 2026-09-08

### English

- Added the Stash server job queue and live task progress to library settings.
- Added a fullscreen landscape lock and collapsible Explore controls in landscape.

### 한국어

- 라이브러리 설정에 Stash 서버 작업 큐와 실시간 작업 진행률을 추가했습니다.
- 전체화면 가로 고정과 가로 화면 Explore 검색·필터 접기 기능을 추가했습니다.

### 简体中文

- 在媒体库设置中添加了 Stash 服务器任务队列和实时任务进度。
- 添加了全屏横屏锁定和横屏 Explore 搜索与筛选折叠功能。

### 繁體中文

- 在媒體庫設定中加入了 Stash 伺服器工作佇列與即時工作進度。
- 加入了全螢幕橫向鎖定與橫向 Explore 搜尋及篩選折疊功能。

## [1.11.1] - 2026-09-07

### English

- Hardened selective scans against empty server paths and improved scan-option accessibility and narrow-screen layout.

### 한국어

- 빈 서버 경로가 선택 스캔에 전달되지 않도록 보강하고 스캔 옵션 접근성과 좁은 화면 레이아웃을 개선했습니다.

### 简体中文

- 阻止选择性扫描提交空服务器路径，并改进了扫描选项的无障碍支持和窄屏布局。

### 繁體中文

- 防止選擇性掃描提交空白伺服器路徑，並改善掃描選項的無障礙支援與窄螢幕版面。

## [1.11.0] - 2026-09-07

### English

- Added Stash Web-compatible library scan options and selective server-folder scanning in Settings.

### 한국어

- 설정에 Stash 웹과 동일한 라이브러리 스캔 옵션과 서버 폴더 선택 스캔을 추가했습니다.

### 简体中文

- 在设置中添加了与 Stash Web 兼容的媒体库扫描选项和服务器文件夹选择扫描。

### 繁體中文

- 在設定中加入了與 Stash Web 相容的媒體庫掃描選項與伺服器資料夾選擇掃描。

## [1.10.7] - 2026-09-04

### English

- Fixed issue #6 by compacting Explore chrome in landscape, presenting active landscape playback fullscreen, and making Back exit instead of revealing details over background playback.

### 한국어

- 가로 화면에서 탐색 상단 UI를 압축하고 재생 중인 영상을 전체 화면으로 표시하며, 뒤로가기가 배경 재생 위에 상세 화면을 노출하지 않고 플레이어를 종료하도록 이슈 #6을 수정했습니다.

### 简体中文

- 修复了问题 #6：横屏时精简探索页顶部界面、以全屏显示正在播放的视频，并让返回键退出播放器，而不是在后台播放上显示详情页。

### 繁體中文

- 修正了問題 #6：橫向畫面時精簡探索頁頂部介面、以全螢幕顯示正在播放的影片，並讓返回鍵退出播放器，而不是在背景播放上顯示詳細頁面。

## [1.10.6] - 2026-08-29

### English

- Fixed selecting Random sort again reusing the same `random_0` order instead of generating a fresh stable seed.

### 한국어

- 무작위 정렬을 다시 선택해도 같은 `random_0` 순서를 재사용하던 문제를 수정해 매번 새 순서로 섞이도록 했습니다.

### 简体中文

- 修复了重复选择随机排序时仍复用相同 `random_0` 顺序的问题，现在每次都会生成新的稳定随机顺序。

### 繁體中文

- 修正了重複選擇隨機排序時仍重用相同 `random_0` 順序的問題，現在每次都會產生新的穩定隨機順序。

## [1.10.5] - 2026-08-29

### English

- Kept drag-preview seeks fast at the nearest keyframe while making the final released seek land at the exact requested position.

### 한국어

- 드래그 미리보기는 가까운 키프레임으로 빠르게 이동하고, 손을 뗀 최종 탐색은 지정한 위치에 정확히 도착하도록 수정했습니다.

### 简体中文

- 拖动预览仍快速跳至最近关键帧，松手后的最终跳转则精确到达指定位置。

### 繁體中文

- 拖曳預覽仍快速跳至最近關鍵影格，放開後的最終跳轉則精確到達指定位置。

## [1.10.4] - 2026-08-29

### English

- Fixed seek playback resuming audio before Media3 finished buffering the target video frame.

### 한국어

- 탐색 후 Media3가 이동 위치의 영상 프레임을 준비하기 전에 오디오부터 재생되던 문제를 수정했습니다.

### 简体中文

- 修复了跳转后 Media3 尚未准备好目标视频帧时音频就先开始播放的问题。

### 繁體中文

- 修正了跳轉後 Media3 尚未準備好目標影片畫面時音訊就先開始播放的問題。

## [1.10.3] - 2026-08-17

### English

- Fixed the Unwatched discovery filter including partially watched videos that had resume progress but no completed play count.

### 한국어

- 미시청 탐색 필터에 재생 횟수는 없지만 이어보기 기록이 있는 일부 시청 영상이 포함되던 문제를 수정했습니다.

### 简体中文

- 修复了未观看筛选仍会显示已有续播进度但播放次数为零的部分观看视频的问题。

### 繁體中文

- 修正了未觀看篩選仍會顯示已有續播進度但播放次數為零的部分觀看影片的問題。

## [1.10.2] - 2026-08-16

### English

- Fixed long-press playback multipliers above 3x being silently capped, so 2x playback with a 2x hold now reaches 4x.

### 한국어

- 3배속을 넘는 롱프레스 배율이 자동 제한되던 문제를 수정하여 2배속 재생 중 2배속 롱프레스가 실제 4배속으로 적용됩니다.

### 简体中文

- 修复了长按倍速超过 3 倍时被静默限制的问题，现在 2 倍播放配合 2 倍长按可实际达到 4 倍速。

### 繁體中文

- 修正了長按倍速超過 3 倍時被靜默限制的問題，現在 2 倍播放配合 2 倍長按可實際達到 4 倍速。

## [1.10.1] - 2026-08-16

### English

- Fixed randomized Browse/Explore playback queues being shuffled a second time instead of preserving the randomized result order.
- Added a visible shuffle switch to the player overflow menu, kept manually selected speed across videos, and made long-press speed multiply the current speed.

### 한국어

- 탐색의 무작위 결과를 재생목록으로 만들 때 다시 섞이던 문제를 수정하여 화면에 표시된 무작위 순서를 유지합니다.
- 플레이어 점 3개 메뉴에 무작위 재생 스위치를 표시하고, 영상 전환 시 설정한 배속을 유지하며, 롱프레스 배속이 현재 배속에 곱해지도록 변경했습니다.

### 简体中文

- 修复了浏览/探索的随机结果在生成播放列表时被再次打乱的问题，现在会保留界面显示的随机顺序。
- 在播放器三点菜单中加入可见的随机播放开关，切换视频时保留手动设置的倍速，并让长按倍速与当前倍速相乘。

### 繁體中文

- 修正了瀏覽/探索的隨機結果在建立播放清單時被再次打亂的問題，現在會保留介面顯示的隨機順序。
- 在播放器三點選單中加入可見的隨機播放開關，切換影片時保留手動設定的倍速，並讓長按倍速與目前倍速相乘。

## [1.10.0] - 2026-08-16

### English

- Home Continue Watching now restores the complete active playback queue and current item after an app restart, keeping both previously viewed and remaining items while resuming the saved playback position.

### 한국어

- 앱을 다시 시작한 뒤 홈의 이어보기를 선택하면 마지막 재생 위치와 함께 활성 재생목록 전체와 현재 항목을 복원하여, 이미 본 항목과 남은 항목을 모두 유지합니다.

### 简体中文

- 重新启动应用后，从主页选择继续观看时会恢复完整的当前播放列表和正在播放的项目，并在续播已保存进度的同时保留已观看及剩余的所有项目。

### 繁體中文

- 重新啟動應用程式後，從首頁選擇繼續觀看時會還原完整的目前播放清單和正在播放的項目，並在續播已儲存進度的同時保留已觀看及剩餘的所有項目。

## [1.9.3] - 2026-06-21

### English

- Lowered the Stash Tag review slider minimum to 0% and requests stashai predictions with a 0% query threshold so low-confidence candidates can be reviewed when needed.

### 한국어

- Stash Tag 검토 슬라이더 하한을 0%로 낮추고 stashai 예측 요청도 0% 임계값으로 보내 낮은 신뢰도의 후보까지 필요 시 검토할 수 있도록 했습니다.

### 简体中文

- 将 Stash Tag 审核滑块的最低值降至 0%，并以 0% 查询阈值请求 stashai 预测，以便在需要时查看低置信度候选项。

### 繁體中文

- 將 Stash Tag 審核滑桿的最低值降至 0%，並以 0% 查詢閾值請求 stashai 預測，以便在需要時檢視低信心候選項。

## [1.9.2] - 2026-06-21

### English

- Added a Stash Tag guidance dialog for missing or stale generated sprite/thumbs/VTT resources instead of showing a raw asset HTTP 404 error.
- Added a Stash Tag dialog action that generates the current scene's sprite/thumbs/VTT resources in Stash, waits for the job to finish, and retries analysis automatically.

### 한국어

- Stash Tag에서 생성된 sprite/thumbs/VTT 리소스가 없거나 오래된 경우 원시 asset HTTP 404 대신 안내 팝업을 표시하도록 개선했습니다.
- Stash Tag 안내 팝업에서 현재 영상의 sprite/thumbs/VTT 리소스를 Stash에서 생성하고, 작업 완료 후 분석을 자동 재시도하는 액션을 추가했습니다.

### 简体中文

- 当 Stash Tag 缺少或遇到过期的 sprite/thumbs/VTT 生成资源时，改为显示指导弹窗，而不是原始 asset HTTP 404 错误。
- 在 Stash Tag 指导弹窗中新增操作，可在 Stash 中生成当前场景的 sprite/thumbs/VTT 资源，等待任务完成后自动重试分析。

### 繁體中文

- 當 Stash Tag 缺少或遇到過期的 sprite/thumbs/VTT 產生資源時，改為顯示指引彈窗，而不是原始 asset HTTP 404 錯誤。
- 在 Stash Tag 指引彈窗中新增操作，可在 Stash 中產生目前場景的 sprite/thumbs/VTT 資源，等待工作完成後自動重試分析。

## [1.9.1] - 2026-06-21

### English

- Added a Watch Page Stash Tag action that analyzes the current scene sprite/VTT with the local stashai service, lets users review thresholded tag suggestions, remove false positives, and apply selected tags back to Stash.

### 한국어

- Watch Page에 현재 영상의 sprite/VTT를 로컬 stashai 서비스로 분석하고, threshold 기반 태그 후보를 검토·제외한 뒤 선택 태그를 Stash에 적용하는 Stash Tag 액션을 추가했습니다.

### 简体中文

- 在 Watch Page 新增 Stash Tag 操作，可使用本地 stashai 服务分析当前场景的 sprite/VTT，按 threshold 查看标签建议、移除误报，并将选中的标签应用回 Stash。

### 繁體中文

- 在 Watch Page 新增 Stash Tag 操作，可使用本機 stashai 服務分析目前場景的 sprite/VTT，依 threshold 檢視標籤建議、移除誤判，並將選取的標籤套用回 Stash。

## [1.8.0] - 2026-06-06

### English

- Added a Playback setting to swap the left/right brightness and volume side-drag gestures.

### 한국어

- 플레이어 좌우 가장자리 세로 드래그의 밝기/음량 위치를 바꾸는 재생 설정을 추가했습니다.

### 简体中文

- 新增播放设置，可交换左右边缘纵向拖动的亮度和音量手势位置。

### 繁體中文

- 新增播放設定，可交換左右邊緣縱向拖動的亮度與音量手勢位置。

## [1.7.11] - 2026-06-02

### English

- Added a scene O-Count comparator filter for Browse/Explore, saved/recent filters, active chips, and Stash GraphQL scene queries.
- Fixed the O-Count active filter clear action label so it no longer says “Clear duration”.

### 한국어

- 둘러보기/탐색, 저장/최근 필터, 활성 칩, Stash GraphQL 영상 조회에서 사용할 수 있는 영상 O-Count 비교 필터를 추가했습니다.
- O-Count 활성 필터 해제 버튼이 “길이 해제”로 표시되던 문구를 바로잡았습니다.

### 简体中文

- 新增场景 O-Count 比较筛选器，可用于浏览/探索、保存/最近筛选器、活动筛选标签和 Stash GraphQL 场景查询。
- 修正 O-Count 活动筛选器清除操作的文案，不再显示为“清除持续时间”。

### 繁體中文

- 新增場景 O-Count 比較篩選器，可用於瀏覽/探索、儲存/最近篩選器、作用中篩選標籤與 Stash GraphQL 場景查詢。
- 修正 O-Count 作用中篩選器清除操作的文案，不再顯示為「清除持續時間」。

## [1.7.10] - 2026-05-28

### English

- Added a playback setting for long-press fast-forward speed so users can choose how much faster video plays while holding the gesture.

### 한국어

- 길게 누르기 빨리감기 재생 속도 설정을 추가해, 제스처를 누르고 있는 동안 영상이 얼마나 빠르게 재생될지 사용자가 선택할 수 있게 했습니다.

### 简体中文

- 新增长按快进播放速度设置，用户可以选择按住手势时视频加速播放的倍速。

### 繁體中文

- 新增長按快轉播放速度設定，使用者可以選擇按住手勢時影片加速播放的倍速。

## [1.7.9] - 2026-05-22

### English

- Moved the photo viewer page-change HUD from the raised lower-center position to the bottom edge so it blocks less of the image while viewing.

### 한국어

- 사진 뷰어에서 이미지를 넘길 때 뜨는 페이지 변경 HUD를 하단 가장자리로 내려 감상 중 이미지를 덜 가리도록 했습니다.

### 简体中文

- 将照片查看器翻页时显示的页码 HUD 从偏上的底部位置移到屏幕底边，减少观看时对图片的遮挡。

### 繁體中文

- 將照片檢視器翻頁時顯示的頁碼 HUD 從偏上的底部位置移到螢幕底邊，減少觀看時對圖片的遮擋。

## [1.7.8] - 2026-05-21

### English

- Added active-video preloading with a larger ExoPlayer forward buffer and an app-cache-backed media data source so repeat/nearby seeks can reuse already fetched stream chunks.

### 한국어

- 현재 재생 중인 영상에 더 큰 ExoPlayer 선행 버퍼와 앱 캐시 기반 미디어 데이터 소스를 적용해, 반복/근접 seek 시 이미 받아온 스트림 조각을 재사용하도록 했습니다.

### 简体中文

- 为当前播放视频加入更大的 ExoPlayer 前向缓冲与基于应用缓存的媒体数据源，让重复或相近的拖动跳转可复用已获取的流片段。

### 繁體中文

- 為目前播放影片加入更大的 ExoPlayer 前向緩衝與基於應用快取的媒體資料來源，讓重複或相近的拖曳跳轉可重用已取得的串流片段。

## [1.7.7] - 2026-05-20

### English

- Improved the Shorts feed's client-side recommendation refresh so recent local interactions are penalized and asynchronously loaded liked-scene similarity scores reorder only the safe tail without changing the Settings-owned max-duration filter.
- Reworked the public README around the end-user install and viewing experience, added a polished screenshot hero, and updated localized release references to v1.7.7.

### 한국어

- Shorts 피드의 클라이언트 측 추천 갱신을 개선해 최근 로컬 상호작용은 순위에서 낮추고, 비동기로 도착한 좋아요 기반 유사도 점수는 설정 기반 최대 길이 필터를 건드리지 않은 채 안전한 tail만 재정렬하도록 했습니다.
- 공개 README를 설치/감상 사용자 관점으로 다시 구성하고, 스크린샷 히어로 이미지를 추가했으며, 현지화 README의 공개 릴리스 표기를 v1.7.7로 갱신했습니다.

### 简体中文

- 改进 Shorts 信息流的客户端推荐刷新：近期本地互动会被降权，异步加载的已喜欢相似度分数只会重排安全尾部，并保持由设置控制的最长时长筛选不变。
- 以终端用户安装和观看体验为中心重写公开 README，新增精修截图主视觉，并将本地化 README 的公开版本引用更新为 v1.7.7。

### 繁體中文

- 改進 Shorts 資訊流的用戶端推薦刷新：近期本地互動會被降權，非同步載入的已喜歡相似度分數只會重排安全尾段，並維持由設定控制的最長時長篩選不變。
- 以終端使用者安裝與觀看體驗為中心重寫公開 README，新增精修截圖主視覺，並將在地化 README 的公開版本引用更新為 v1.7.7。

## [1.7.6] - 2026-05-20

### English

- Hid the photo viewer top bar while appreciation mode is active, keeping image viewing cleaner while leaving the appreciation toggle reachable from the compact tools rail.

### 한국어

- 사진 뷰어 감상 모드에서는 상단바를 숨겨 이미지를 더 깔끔하게 볼 수 있게 하고, 감상 모드 토글은 하단 도구 레일에서 계속 접근할 수 있게 했습니다.

### 简体中文

- 照片查看器启用欣赏模式时隐藏顶部栏，让图片浏览更干净，同时仍可从底部紧凑工具栏切换欣赏模式。

### 繁體中文

- 照片檢視器啟用欣賞模式時隱藏頂部列，讓圖片瀏覽更乾淨，同時仍可從底部精簡工具列切換欣賞模式。

## [1.7.5] - 2026-05-19

### English

- Re-published the latest Gallery back-navigation preservation patch as a requested 1.7.5 release tag, keeping the app version metadata and public APK release assets aligned.

### 한국어

- 요청에 따라 최신 갤러리 뒤로 가기 상태 보존 패치를 1.7.5 릴리즈 태그로 다시 배포하고, 앱 버전 메타데이터와 공개 APK 릴리즈 자산을 맞췄습니다.

### 简体中文

- 按要求将最新的图库返回导航状态保留补丁重新发布为 1.7.5 版本标签，并同步应用版本元数据与公开 APK 发布资源。

### 繁體中文

- 依要求將最新的圖庫返回導覽狀態保留修補重新發佈為 1.7.5 版本標籤，並同步應用版本中繼資料與公開 APK 發佈資產。

## [1.7.4] - 2026-05-19

### English

- Preserved Gallery detail photo-grid loaded pages and viewport position when returning from the photo viewer, while resetting that viewport when switching to a different gallery.
- Added regression coverage for Gallery detail load-more/back navigation state preservation.

### 한국어

- 사진 뷰어에서 돌아올 때 갤러리 상세 사진 그리드의 추가 로드된 페이지와 스크롤 위치가 유지되도록 하고, 다른 갤러리로 이동할 때는 해당 위치를 초기화했습니다.
- 갤러리 상세 추가 로드/뒤로 가기 상태 보존 회귀 테스트를 추가했습니다.

### 简体中文

- 从照片查看器返回时保留图库详情照片网格已加载的分页和滚动位置，同时在切换到其他图库时重置该位置。
- 新增图库详情加载更多/返回导航状态保留的回归测试。

### 繁體中文

- 從照片檢視器返回時保留圖庫詳情照片網格已載入的分頁與捲動位置，同時在切換到其他圖庫時重置該位置。
- 新增圖庫詳情載入更多/返回導覽狀態保留的迴歸測試。

## [1.7.3] - 2026-05-18

### English

- Fixed playlist playback for scenes whose saved resume position is already at the watched threshold, restarting them from the beginning instead of immediately auto-advancing to the next queued scene.
- Added regression coverage for watched-threshold resume handling, including the exact cutoff boundary.

### 한국어

- 저장된 이어보기 위치가 이미 시청 완료 기준에 도달한 재생목록 영상을 열 때 다음 항목으로 즉시 넘어가지 않고 처음부터 재생되도록 수정했습니다.
- 시청 완료 기준의 경계값을 포함해 이어보기 위치 재시작 정책 회귀 테스트를 추가했습니다.

### 简体中文

- 修复播放列表中已保存到已看完阈值位置的影片会立即跳到下一项的问题，现在会从开头重新播放。
- 新增已看完阈值与边界位置的续播回归测试。

### 繁體中文

- 修復播放列表中已儲存到已看完門檻位置的影片會立即跳到下一項的問題，現在會從開頭重新播放。
- 新增已看完門檻與邊界位置的續播回歸測試。

## [1.7.2] - 2026-05-18

### English

- Fixed the public release workflow so Korean, Simplified Chinese, and Traditional Chinese README files are copied into the sanitized public repository snapshot.
- Added release workflow regression coverage and validation so localized README links cannot be published as broken links again.
- Updated README current-release badges/copy to point at v1.7.2.

### 한국어

- 공개 릴리즈 workflow가 정리된 공개 저장소 스냅샷에 한국어, 중국어 간체, 중국어 번체 README 파일을 함께 복사하도록 수정했습니다.
- 현지화 README 링크가 다시 깨진 상태로 배포되지 않도록 릴리즈 workflow 회귀 테스트와 필수 파일 검증을 추가했습니다.
- README의 현재 공개 릴리즈 표기를 v1.7.2로 갱신했습니다.

### 简体中文

- 修复公开发布 workflow，使其在生成净化后的公开仓库快照时包含韩语、简体中文和繁体中文 README 文件。
- 新增发布 workflow 回归测试和必需文件校验，防止本地化 README 链接再次以损坏状态发布。
- 将 README 中的当前公开版本更新为 v1.7.2。

### 繁體中文

- 修復公開發布 workflow，使其在產生淨化後的公開儲存庫快照時包含韓文、簡體中文和繁體中文 README 檔案。
- 新增發布 workflow 回歸測試與必要檔案驗證，避免本地化 README 連結再次以失效狀態發布。
- 將 README 中的目前公開版本更新為 v1.7.2。

## [1.7.1] - 2026-05-17

### English

- Fixed the Home tab crash that could occur in Chinese/localized app languages when multiple quick action labels resolve to the same translated text.
- Keyed Home quick actions and their icons with stable locale-independent identifiers instead of visible labels.
- Added regression coverage for unique Home quick action keys so localized label collisions cannot break the Compose lazy row again.

### 한국어

- 중국어 등 현지화 앱 언어에서 홈 빠른 실행 라벨이 같은 번역 텍스트로 겹칠 때 홈 탭이 종료될 수 있던 문제를 수정했습니다.
- 홈 빠른 실행 항목과 아이콘을 표시 라벨이 아니라 로케일과 무관한 안정 식별자로 매칭하도록 바꿨습니다.
- 현지화 라벨 중복이 Compose lazy row를 다시 깨뜨리지 않도록 홈 빠른 실행 키 고유성 회귀 테스트를 추가했습니다.

### 简体中文

- 修复在中文等本地化语言下，多个首页快捷操作显示为相同翻译文本时可能导致首页崩溃的问题。
- 首页快捷操作及其图标改用与语言无关的稳定标识符，而不是可见标签文本。
- 新增首页快捷操作 key 唯一性的回归测试，防止本地化标签冲突再次破坏 Compose lazy row。

### 繁體中文

- 修復在中文等本地化語言下，多個首頁快捷操作顯示為相同翻譯文字時可能導致首頁崩潰的問題。
- 首頁快捷操作及其圖示改用與語言無關的穩定識別碼，而不是可見標籤文字。
- 新增首頁快捷操作 key 唯一性的回歸測試，避免本地化標籤衝突再次破壞 Compose lazy row。

## [1.7.0] - 2026-05-17

### English

- Added Simplified Chinese and Traditional Chinese app language options, including localized Android string resources.
- Added Simplified Chinese and Traditional Chinese README files and linked them from the existing README badges.
- Added Settings access to Stash's "create galleries from folders containing images" server option, plus a guarded library scan action.
- Verified the current feature set with unit tests, debug assembly, lint, resource checks, and placeholder parity checks for the new Chinese resources.

### 한국어

- 중국어 간체와 중국어 번체 앱 언어 옵션을 추가하고 Android 문자열 리소스를 현지화했습니다.
- 중국어 간체와 중국어 번체 README를 추가하고 기존 README 배지에서 연결했습니다.
- 설정에서 Stash 서버의 "이미지가 들어있는 폴더로부터 갤러리 생성" 옵션을 확인/변경하고, 확인 모달 뒤 라이브러리 스캔을 시작할 수 있게 했습니다.
- 새 중국어 리소스의 placeholder parity 확인을 포함해 unit test, debug assemble, lint, 리소스 검증으로 현재 기능 세트를 확인했습니다.

### 简体中文

- 新增简体中文和繁体中文应用语言选项，并加入对应的 Android 字符串资源。
- 新增简体中文和繁体中文 README，并从现有 README 徽章链接。
- 在设置中加入 Stash 服务器的“从包含图片的文件夹创建图库”选项，并提供带确认弹窗的媒体库扫描操作。
- 通过单元测试、debug 构建、lint、资源检查，以及新中文资源的占位符一致性检查验证当前功能。

### 繁體中文

- 新增簡體中文和繁體中文應用程式語言選項，並加入對應的 Android 字串資源。
- 新增簡體中文和繁體中文 README，並從現有 README 徽章連結。
- 在設定中加入 Stash 伺服器的「從包含圖片的資料夾建立圖庫」選項，並提供帶確認對話框的媒體庫掃描操作。
- 透過單元測試、debug 建置、lint、資源檢查，以及新中文資源的佔位符一致性檢查驗證目前功能。

## [1.6.12] - 2026-05-17

### English

- Fixed folder-created Stash galleries so blank gallery titles fall back to the server folder name before falling back to the numeric gallery ID.
- Removed the custom Gallery > Images > Folders mode now that Stash can create folder-backed galleries directly.
- Kept Gallery parent-folder filtering intact for server-backed galleries while simplifying the Images tab display modes to Grid and Wall.
- Updated regression coverage for folder-backed gallery naming and the retired image-folder grouping mode.

### 한국어

- Stash에서 폴더로 생성된 갤러리의 제목이 비어 있을 때 숫자 ID로 표시되기 전에 서버 폴더 이름을 표시하도록 수정했습니다.
- Stash 자체의 폴더 기반 갤러리 생성 기능을 사용하도록, 앱의 별도 Gallery > Images > Folders 모드를 제거했습니다.
- 서버 기반 갤러리의 부모 폴더 필터는 유지하고, Images 탭 표시 모드는 Grid와 Wall로 단순화했습니다.
- 폴더 기반 갤러리 이름 fallback과 제거된 이미지 폴더 그룹핑 모드에 맞춰 회귀 테스트를 갱신했습니다.

## [1.6.11] - 2026-05-17

### English

- Reworked Gallery > Images > Folders to build folder cards from the currently loaded image results for faster first paint instead of blocking on a full server folder index.
- Kept folder drill-in server-backed and exact, so opening a folder loads all direct images in that folder with a parent-folder filter.
- Added lazy exact folder counts for visible folder cards using batched GraphQL image-count lookups, while keeping folder cards visible if count hydration fails.
- Added parent-folder metadata parsing for images and regression coverage for image-backed folder grouping, exact folder detail, and batched count queries.

### 한국어

- Gallery > Images > Folders에서 전체 서버 폴더 인덱스를 기다리지 않고 현재 로드된 이미지 결과를 폴더별로 묶어 폴더 카드를 더 빠르게 표시하도록 개선했습니다.
- 폴더 진입은 서버 기반 정확 조회를 유지해, 선택한 폴더의 직접 이미지를 parent-folder 필터로 전체 페이지네이션합니다.
- 표시된 폴더 카드의 정확한 이미지 개수는 batched GraphQL 조회로 나중에 채우고, 개수 조회가 실패해도 폴더 카드는 그대로 유지합니다.
- 이미지 parent-folder 메타데이터 파싱과 이미지 기반 폴더 그룹핑, 정확한 폴더 상세, batched count 조회 회귀 테스트를 추가했습니다.

## [1.6.9] - 2026-05-17

### English

- Fixed Gallery > Images folder mode so selecting a folder loads that folder's images from Stash with a server-side directory filter instead of showing only the images already loaded on the current page.
- Replaced the folder-card index with a server-backed folder query, so folder browsing is no longer limited to the partially loaded global image grid.
- Preserved folder-relative photo viewer order, folder paging, path/random sort behavior, and separate folder index/detail loading states.
- Updated the release workflow action runtime so patch releases publish with the current GitHub Actions platform.

### 한국어

- Gallery > Images의 폴더별 보기에서 폴더를 선택하면 현재 페이지에 이미 로딩된 일부 이미지만 보여주는 대신, Stash 서버의 디렉터리 필터로 해당 폴더 이미지를 다시 조회하도록 수정했습니다.
- 폴더 카드 목록을 서버 기반 폴더 조회로 전환해, 폴더 브라우징이 일부 로딩된 전체 이미지 그리드에 제한되지 않도록 했습니다.
- 폴더 내부 사진 뷰어 순서, 폴더별 페이지네이션, 경로/랜덤 정렬 동작, 폴더 목록/상세 로딩 상태 분리를 유지했습니다.
- 패치 릴리스가 최신 GitHub Actions 환경에서 배포되도록 릴리스 워크플로 런타임을 갱신했습니다.

## [1.6.8] - 2026-05-17

### English

- Fixed Gallery > Images folder mode so the normal image grid, folder list, and selected folder detail each keep separate scroll positions when opening and dismissing the photo viewer.
- Added regression coverage for the distinct folder-mode scroll states so folder cards and folder images cannot overwrite each other's viewport anchors.

### 한국어

- Gallery > Images의 폴더별 보기에서 일반 이미지 그리드, 폴더 목록, 선택한 폴더 내부가 각각 별도 스크롤 위치를 유지하도록 수정해 사진 뷰어를 열었다가 닫아도 스크롤이 초기화되지 않게 했습니다.
- 폴더 카드와 폴더 내부 이미지가 서로 다른 viewport anchor를 덮어쓰지 않도록 별도 스크롤 상태 회귀 테스트를 추가했습니다.

## [1.6.7] - 2026-05-17

### English

- Fixed media route back-navigation restoration so Browse, Explore, Gallery, and Image results/page state are preserved after opening the player or photo viewer and pressing back.
- Prevented preserved media routes from unconditionally reloading page 1 on re-entry while still reloading when filters, sort, source, or query actually change.
- Cleared cancelled transient loading flags on route disposal so interrupted loads do not leave preserved lists stuck in a loading state.

### 한국어

- Browse, Explore, Gallery, Image에서 플레이어 또는 사진 뷰어를 열었다가 뒤로 돌아올 때 결과/page 상태가 유지되도록 뒤로가기 복원 문제를 수정했습니다.
- 보존된 미디어 Route가 재진입 시 1페이지를 무조건 다시 불러오지 않도록 막고, 필터/정렬/소스/검색어가 실제로 바뀐 경우에는 정상 재로드되도록 했습니다.
- 화면 전환으로 진행 중이던 로드가 취소될 때 임시 `isLoading` 상태를 정리해, 보존된 목록이 로딩 상태에 갇히지 않도록 했습니다.

## [1.6.6] - 2026-05-16

### English

- Preserved Browse, Explore, Gallery, Gallery detail, and Queue scroll positions when opening a player or photo viewer and pressing back.
- Added regression coverage that verifies media routes own and wire explicit lazy scroll state for their list/grid containers.

### 한국어

- Browse, Explore, Gallery, Gallery 상세, Queue에서 플레이어 또는 사진 뷰어를 열었다가 뒤로 돌아와도 목록/그리드 스크롤 위치가 유지되도록 수정했습니다.
- 미디어 Route가 명시적인 lazy scroll state를 소유하고 실제 목록/그리드 컨테이너에 연결하는지 검증하는 회귀 테스트를 추가했습니다.

## [1.6.5] - 2026-05-15

### English

- Refined the Browse/Explore discovery toolbar by moving video filter shortcuts into a Gallery-style filter group row below the primary sort/random/view controls, while preserving active filter chips and selection-mode behavior.
- Retired the legacy Search tab surface and migrated remaining reusable query/page-size/playback-continuation concepts to Discovery/Explore naming without removing normal text search inputs in Gallery or filter sheets.

### 한국어

- Browse/Explore 탐색 툴바에서 영상 필터 바로가기를 기본 정렬/랜덤/보기 컨트롤과 분리하고, Gallery 스타일의 필터 그룹 row로 배치했습니다. active filter chip과 선택 모드 동작은 유지했습니다.
- 더 이상 사용하지 않는 legacy Search 탭 표면을 제거하고, 계속 필요한 query/page-size/playback continuation 개념은 Discovery/Explore 명칭으로 정리했습니다. Gallery와 필터 시트의 일반 텍스트 검색 입력은 유지했습니다.

## [1.6.4] - 2026-05-15

### English

- Fixed Gallery > Images Folders drill-in so opening a photo uses the selected folder grid's image order for the full-screen viewer and next/previous navigation.
- Added regression coverage that protects folder viewer requests from falling back to original flat-image indexes after folder sorting.

### 한국어

- Gallery > Images의 폴더별 보기에서 폴더 안 사진을 열 때 전체화면 뷰어와 이전/다음 이동이 선택한 폴더 그리드 순서를 그대로 따르도록 수정했습니다.
- 폴더 정렬 이후에도 뷰어가 원래 전체 이미지 목록 인덱스로 되돌아가지 않도록 회귀 테스트를 추가했습니다.

## [1.6.3] - 2026-05-15

### English

- Fixed Gallery > Images Folders mode so Random sort fetches images by path first and then applies a stable seed-based shuffle to folder cards, instead of grouping an image-randomized page.
- Kept non-folder image modes on Stash's seeded random server sort, preserving the existing grid and wall random behavior.
- Added regression coverage for folder-mode random server sorting and folder-level randomization that is independent of the loaded image order.

### 한국어

- Gallery > Images의 폴더별 보기에서 무작위 정렬 시 이미지 목록을 먼저 랜덤으로 받아온 뒤 폴더로 묶던 문제를 수정하고, 경로 기준으로 폴더를 만든 다음 폴더 카드 단위로 안정적인 seed 기반 셔플을 적용하도록 변경했습니다.
- 폴더별 보기가 아닌 이미지 그리드/벽 모드에서는 기존처럼 Stash의 seed 기반 랜덤 서버 정렬을 유지합니다.
- 폴더별 무작위 정렬이 로딩된 이미지 순서가 아니라 폴더 단위 순서에 적용되는지 검증하는 회귀 테스트를 추가했습니다.

## [1.6.2] - 2026-05-14

### English

- Changed Gallery > Images Folders mode from inline section headers to gallery-like folder cards that open one level deeper into the selected folder.
- Sorted folder cards and in-folder images by normalized filesystem path, including descending path order when the Image sort direction is toggled.
- Kept full-screen photo viewer navigation anchored to the original loaded image list so folder drill-down cards still open at the correct photo.

### 한국어

- Gallery > Images의 폴더별 보기 방식을 인라인 섹션 헤더 대신 갤러리처럼 보이는 폴더 카드로 바꾸고, 선택한 폴더 안으로 한 뎁스 들어가 사진을 보도록 개선했습니다.
- 폴더 카드와 폴더 내부 사진을 정규화된 파일 경로 기준으로 정렬하며, Image 정렬 방향을 내림차순으로 바꾸면 경로별 결과도 내림차순으로 표시합니다.
- 폴더 안 사진을 열어도 전체 화면 사진 뷰어가 기존에 불러온 이미지 목록의 정확한 위치에서 시작하도록 유지했습니다.

## [1.6.1] - 2026-05-14

### English

- Added an image-only Folders display mode in Gallery > Images, grouping loaded photos by parent folder while preserving the original viewer order.
- Persisted the photo viewer Fit/Original display mode across viewer sessions with safe defaults and regression coverage.
- Added focused model/settings tests and an independent OpenClaw follow-up review for the folder view and viewer display-mode persistence.

### 한국어

- Gallery > Images에 이미지 전용 Folders 보기 모드를 추가해, 불러온 사진을 상위 폴더별로 묶으면서 기존 뷰어 순서를 유지합니다.
- 사진 뷰어의 맞춤/Fit 및 원본/Original 표시 모드를 세션 간 저장하도록 개선하고 안전한 기본값과 회귀 테스트를 추가했습니다.
- 폴더 보기와 뷰어 표시 모드 저장 동작에 대한 모델/설정 테스트와 OpenClaw 후속 독립 리뷰를 추가했습니다.

## [1.6.0] - 2026-05-14

### English

- Added a native Gallery tab with GraphQL-backed gallery browsing, detail photo grids, full-screen photo viewing, zoom/pan gestures, preloading, and Web-parity toolbar controls.
- Added a global Image browsing mode with sort/random/page-size/display controls, ImageFilterType GraphQL filtering, saved/recent image filters, and Gallery/Image mode persistence.
- Expanded photo-viewer controls with slideshow, display mode, rating and O-count actions, linked gallery access, appreciation mode, compact one-row bottom chrome, and details rows including the image path.
- Improved Gallery/Image metadata parsing and display fallbacks, including privacy-safe basename titles, decoded filenames, VisualFile field selections, count fields, and retained toolbar/filter preferences.
- Polished Gallery selection, list/wall card views, read-only detail panels, entity filters, saved/recent filters, and final QA/debug-release handoff for the Gallery and Image workflows.
- Fixed Stash GraphQL VisualFile selections and preserved user-chosen HTTP Stash auth behavior.

### 한국어

- GraphQL 기반 갤러리 탐색, 상세 사진 그리드, 전체 화면 사진 뷰어, 줌/팬 제스처, 다음 이미지 preloading, Web parity 툴바를 갖춘 네이티브 Gallery 탭을 추가했습니다.
- 정렬/랜덤/페이지 크기/표시 모드, ImageFilterType GraphQL 필터, 이미지 저장/최근 필터, Gallery/Image 모드 저장을 갖춘 전역 Image 탐색 모드를 추가했습니다.
- 슬라이드쇼, 표시 모드, 별점과 O-count 조작, 연결 갤러리 접근, 감상 모드, 한 줄 compact 하단 크롬, 이미지 경로를 포함한 상세정보 행으로 사진 뷰어 조작을 확장했습니다.
- 개인정보 보호용 basename 제목 fallback, 파일명 디코딩, VisualFile 필드 선택, count 필드, 툴바/필터 선호 저장 등 Gallery/Image 메타데이터 파싱과 표시 안정성을 개선했습니다.
- Gallery 선택, 목록/벽 카드 보기, 읽기 전용 상세 패널, 엔티티 필터, 저장/최근 필터, Gallery/Image 최종 QA/debug release 전달을 다듬었습니다.
- Stash GraphQL VisualFile selection 문제를 수정하고 사용자가 선택한 HTTP Stash 인증 정책을 유지했습니다.

## [1.5.2] - 2026-05-11

### English

- Fixed device authentication app lock activation when the app uses an in-app language context, so the biometric/device-credential prompt can still open from Settings.

### 한국어

- 앱 언어 설정용 컨텍스트를 사용하는 상태에서도 Settings에서 생체/기기 인증 프롬프트가 열리도록, 기기 인증 앱 잠금 활성화 문제를 수정했습니다.

## [1.5.1] - 2026-05-10

### English

- Fixed the device authentication app lock option so devices with weak biometric enrollment or device credentials can enable and use app lock.

### 한국어

- 약한 생체 인증 등록 또는 기기 잠금 인증을 사용할 수 있는 기기에서 앱 잠금 옵션을 켜고 사용할 수 있도록 수정했습니다.

## [1.5.0] - 2026-05-10

### English

- Added the Shorts tab with vertical swipe playback, prewarm, full-surface play/pause gestures, seek controls, long-press speed hold, delete actions, and configurable maximum clip duration.
- Added Shorts recommendation learning from likes, not-interested feedback, watch outcomes, and liked-anchor Hybrid/GraphQL similarity signals, plus a Settings reset action.
- Merged Browse and Search into one Explore tab and reserved the center tab for Shorts.
- Added a Home recommended videos row powered by Shorts likes, Favorites, Hybrid/GraphQL similarity, and a broader whole-library candidate pool.
- Added in-app update checks with changelist viewing and APK download/install handoff from Support.
- Removed explanatory UI helper copy and simplified Home by removing the old Explore/Shorts promo sections.
- Preserve password-based Stash sessions across app restarts by storing the login material needed to refresh the session cookie.
- Refreshed README content and screenshots for the 1.5.0 app shape.

### 한국어

- 세로 스와이프 재생, prewarm, 전체 화면 play/pause 제스처, 탐색 컨트롤, 롱프레스 배속, 삭제, 최대 길이 설정을 갖춘 Shorts 탭을 추가했습니다.
- 좋아요, 관심없음, 시청 결과, 좋아요 앵커 기반 Hybrid/GraphQL 유사도 신호를 학습하는 Shorts 추천과 설정 초기화 기능을 추가했습니다.
- 둘러보기와 검색을 하나의 탐색 탭으로 통합하고 중앙 탭을 Shorts로 예약했습니다.
- Shorts 좋아요, 즐겨찾기, Hybrid/GraphQL 유사도, 전체 라이브러리 후보 풀을 사용하는 홈 추천 영상 섹션을 추가했습니다.
- 앱 내 업데이트 확인, 변경 내역 보기, APK 다운로드/설치 연결 흐름을 Support에 추가했습니다.
- 공간을 차지하던 설명성 UI 문구를 제거하고 홈의 기존 탐색/숏츠 홍보 섹션을 정리했습니다.
- 앱 재시작 후에도 ID/비밀번호 기반 Stash 세션을 복구할 수 있도록 session cookie 갱신에 필요한 로그인 정보를 보존합니다.
- 1.5.0 앱 구조에 맞춰 README 내용과 스크린샷을 갱신했습니다.

## [1.4.1] - 2026-05-09

### English

- Refreshed the README for the current app release with new safe-fixture Android screenshots, updated release badges, and copy that reflects the latest player chrome and privacy behavior.
- Fixed thumbnail loading for authenticated Stash sessions by carrying signed thumbnail requests through Browse, Search, and the player playlist drawer.
- Improved blank scene title fallback by requesting the primary file basename from Stash before falling back to `Video {id}`.
- Fixed the Browse/Search grid-list toggle labels so they resolve from the active app language instead of caching Korean text.

### 한국어

- 현재 앱 릴리스에 맞춰 README를 최신 safe-fixture Android 스크린샷, 릴리스 배지, 최신 플레이어 크롬/프라이버시 동작 설명으로 갱신했습니다.
- 인증된 Stash 세션에서 Browse, Search, 플레이어 재생목록 썸네일 요청에 인증 정보를 유지해 썸네일 로딩 문제를 수정했습니다.
- 제목이 비어 있는 scene에서 `Video {id}`로 떨어지기 전에 Stash의 기본 파일 basename을 제목 fallback으로 사용하도록 개선했습니다.
- Browse/Search의 격자/목록 전환 라벨이 한글로 캐싱되지 않고 현재 앱 언어 기준으로 표시되도록 수정했습니다.

## [1.4.0] - 2026-05-09

### English

- Reworked the player chrome toward a screenshot-style layout with title/tool controls at the top and seek/transport/action controls at the bottom.
- Moved automatic player orientation control out of Settings and into the player controls while keeping the existing saved preference.
- Kept compact bar phones locked to portrait outside fullscreen player mode, even when sensor orientation is enabled.

### 한국어

- 플레이어 크롬을 스크린샷 스타일에 맞춰 상단 제목/도구 컨트롤과 하단 탐색/재생/액션 컨트롤 구조로 개편했습니다.
- 자동 화면 방향 제어를 Settings에서 플레이어 컨트롤로 옮기고 기존 저장된 선호값은 유지했습니다.
- 센서 방향이 켜져 있어도 바형 스마트폰은 전체화면 플레이어가 아닐 때 세로 화면을 유지하도록 했습니다.

## [1.3.1] - 2026-05-09

### English

- Made local HTTP Stash connections the default path for server setup and settings, without extra HTTPS recommendation copy or local HTTP confirmation friction.

### 한국어

- 서버 설정과 설정 화면에서 로컬 HTTP Stash 연결을 기본 흐름으로 두고, HTTPS 권장 문구와 로컬 HTTP 확인 단계를 제거했습니다.

## [1.3.0] - 2026-05-09

### English

- Added a seek-preview timeline while scrubbing so the target position is visible against the full duration, not only as a time badge.
- Matched Stash Web title fallback behavior for scenes with blank titles by showing the primary file name instead of `Video {id}` when a file path is available.

### 한국어

- 탐색/스크럽 중 목표 위치가 전체 재생 시간 대비 어디인지 보이도록 seek preview timeline을 추가했습니다.
- 제목이 비어 있는 scene은 파일 경로가 있을 때 `영상 {id}` 대신 기본 파일명을 표시하도록 Stash Web의 제목 fallback 동작과 맞췄습니다.

## [1.2.0] - 2026-05-09

### English

- Redesigned the fullscreen player chrome with a video-first MX Player-style layout that keeps the center of the video clear.
- Restored accessible adjustable/progress semantics for the custom thin seek bar.
- Added the full upstream Stash scene sort criteria to Browse and Search.
- Made player automatic orientation control follow the Settings value without requiring an app restart.

### 한국어

- 전체화면 플레이어 크롬을 영상 중심의 MX Player 스타일로 재설계해 영상 중앙을 가리지 않도록 개선했습니다.
- 커스텀 얇은 탐색 바에 접근성용 조절/진행률 semantics를 복구했습니다.
- Browse와 Search에 Stash 원본 Scene 정렬 기준 전체를 추가했습니다.
- 플레이어 자동 화면 방향 제어가 앱 재시작 없이 설정값을 따르도록 수정했습니다.

## [1.1.0] - 2026-05-08

### English

- Added server setup support for link-only connections without an API key or username/password.
- Improved server settings so onboarding-style connection options are available from Settings.
- Removed the small preview overlay shown during player timeline seek gestures.
- Added playback history localization for the Queue tab.
- Fixed bottom navigation clipping above Android system navigation.
- Kept compact bar phones in portrait outside fullscreen player mode while preserving fullscreen sensor rotation.

### 한국어

- API Key나 ID/비밀번호 없이 링크만으로 접속하는 서버 설정을 추가했습니다.
- 설정 화면에서도 온보딩처럼 서버 연결 방식을 선택할 수 있도록 개선했습니다.
- 플레이어 타임라인 제스처 이동 중 작게 표시되던 프리뷰 오버레이를 제거했습니다.
- Queue 탭의 재생 기록 문구가 영어 설정에서 한글로 나오던 문제를 수정했습니다.
- Android 시스템 내비게이션 위에서 하단 네비게이션 바가 잘리던 문제를 수정했습니다.
- 바형 스마트폰은 전체화면 플레이어가 아닐 때 세로 화면을 유지하고, 전체화면에서는 기존 센서 회전을 보존했습니다.
