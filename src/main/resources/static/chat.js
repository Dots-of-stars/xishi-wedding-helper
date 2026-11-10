document.addEventListener('DOMContentLoaded', function () {
    var role = localStorage.getItem('role') || 'GUEST';
    var roleNames = {
        GROOM: '新郎',
        BRIDE: '新娘',
        FATHER: '爸爸',
        MOTHER: '妈妈',
        SIBLING: '兄弟姐妹',
        HOST: '总管',
        GUEST: '访客'
    };
    var roleAvatars = {
        GROOM: '🤵',
        BRIDE: '👰',
        FATHER: '👨',
        MOTHER: '👩',
        SIBLING: '🏃',
        HOST: '🎙️',
        GUEST: '🙋'
    };

    var roleName = roleNames[role] || '访客';
    var roleAvatar = roleAvatars[role] || '🙋';

    setText('sidebar-role', roleName);
    setText('topbar-role', roleName);
    setText('sidebar-avatar', roleAvatar);
    setText('topbar-avatar', roleAvatar);
    setText('ai-role-label', roleName);

    var gamesNav = document.getElementById('nav-games');
    if (role === 'SIBLING') {
        gamesNav.hidden = true;
    }

    initSidebarNavigation();
    initSidebarToggle();
    initTaskPage(role);
    initAiAssistant(role);
});

function setText(id, text) {
    var element = document.getElementById(id);
    if (element) {
        element.textContent = text;
    }
}

function initSidebarNavigation() {
    var navItems = document.querySelectorAll('.nav-item');
    var views = document.querySelectorAll('.admin-page');

    for (var i = 0; i < navItems.length; i++) {
        navItems[i].addEventListener('click', function () {
            var targetView = this.getAttribute('data-view');
            if (!targetView) {
                return;
            }

            for (var j = 0; j < navItems.length; j++) {
                navItems[j].classList.toggle('is-active', navItems[j] === this);
            }
            for (var k = 0; k < views.length; k++) {
                views[k].hidden = views[k].id !== 'view-' + targetView;
            }

            var isTasks = targetView === 'tasks';
            setText('page-title', isTasks ? '任务管理' : '游戏中心');
            setText('breadcrumb-current', isTasks ? '任务管理' : '游戏中心');
            document.title = isTasks ? '囍事帮管理系统 - 任务管理' : '囍事帮管理系统 - 游戏中心';
            closeSidebar();
        });
    }
}

function initSidebarToggle() {
    var toggle = document.getElementById('sidebar-toggle');
    var overlay = document.getElementById('sidebar-overlay');
    var sidebar = document.getElementById('admin-sidebar');

    toggle.addEventListener('click', function () {
        var open = sidebar.classList.toggle('is-open');
        overlay.classList.toggle('is-visible', open);
    });

    overlay.addEventListener('click', closeSidebar);
}

function closeSidebar() {
    var sidebar = document.getElementById('admin-sidebar');
    var overlay = document.getElementById('sidebar-overlay');
    sidebar.classList.remove('is-open');
    overlay.classList.remove('is-visible');
}

function initTaskPage(role) {
    var taskState = document.getElementById('task-state');
    var taskList = document.getElementById('admin-task-list');
    var filterButtons = document.querySelectorAll('.filter-btn');
    var allTasks = [];
    var currentFilter = 'ALL';
    var canComplete = role === 'SIBLING' || role === 'HOST';

    function normalizeStatus(status) {
        return (status || 'TODO').toUpperCase();
    }

    function updateStats(tasks) {
        var doneCount = tasks.filter(function (task) {
            return normalizeStatus(task.status) === 'DONE';
        }).length;
        setText('task-total', tasks.length);
        setText('task-pending', tasks.length - doneCount);
        setText('task-done', doneCount);
    }

    function filteredTasks() {
        if (currentFilter === 'DONE') {
            return allTasks.filter(function (task) {
                return normalizeStatus(task.status) === 'DONE';
            });
        }
        if (currentFilter === 'TODO') {
            return allTasks.filter(function (task) {
                return normalizeStatus(task.status) !== 'DONE';
            });
        }
        return allTasks;
    }

    function renderTasks() {
        taskList.replaceChildren();
        var tasks = filteredTasks().slice().sort(function (left, right) {
            return (right.id || 0) - (left.id || 0);
        });

        if (tasks.length === 0) {
            taskState.hidden = false;
            taskState.textContent = currentFilter === 'DONE'
                ? '还没有已完成的任务。'
                : '当前没有符合条件的任务。';
            return;
        }

        taskState.hidden = true;
        tasks.forEach(function (task) {
            taskList.appendChild(createTaskCard(task, canComplete));
        });
    }

    function createTaskCard(task, allowComplete) {
        var card = document.createElement('article');
        card.className = 'admin-task-card';

        var marker = document.createElement('span');
        marker.className = 'task-marker status-' + normalizeStatus(task.status).toLowerCase();

        var content = document.createElement('div');
        content.className = 'admin-task-content';

        var heading = document.createElement('div');
        heading.className = 'admin-task-heading';

        var title = document.createElement('h4');
        title.textContent = task.title || '未命名任务';

        var status = document.createElement('span');
        status.className = 'task-status status-' + normalizeStatus(task.status).toLowerCase();
        status.textContent = statusLabel(task.status);

        heading.appendChild(title);
        heading.appendChild(status);

        var meta = document.createElement('p');
        meta.textContent =
            '负责人：' + (task.ownerName || '未指定') +
            ' · 创建于 ' + formatDate(task.createdAt);

        content.appendChild(heading);
        content.appendChild(meta);
        card.appendChild(marker);
        card.appendChild(content);

        if (allowComplete && normalizeStatus(task.status) !== 'DONE') {
            var completeButton = document.createElement('button');
            completeButton.className = 'task-complete-btn';
            completeButton.type = 'button';
            completeButton.textContent = '标记完成';
            completeButton.addEventListener('click', function () {
                completeTask(task, completeButton);
            });
            card.appendChild(completeButton);
        }

        return card;
    }

    async function completeTask(task, button) {
        button.disabled = true;
        button.textContent = '处理中...';

        try {
            await requestJson('/api/tasks/' + task.id + '/status', {
                method: 'PATCH',
                headers: {
                    'Content-Type': 'application/json',
                    'Accept': 'application/json'
                },
                body: JSON.stringify({ status: 'DONE' })
            });
            await loadTasks();
        } catch (error) {
            button.disabled = false;
            button.textContent = '重试完成';
            taskState.hidden = false;
            taskState.textContent = '任务状态更新失败，请重试。';
        }
    }

    async function loadTasks() {
        taskState.hidden = false;
        taskState.textContent = '正在加载任务...';
        taskList.replaceChildren();

        try {
            allTasks = await requestJson('/api/tasks', {
                headers: { 'Accept': 'application/json' }
            });
            updateStats(allTasks);
            renderTasks();
        } catch (error) {
            taskState.textContent = '任务加载失败，请稍后刷新重试。';
        }
    }

    for (var i = 0; i < filterButtons.length; i++) {
        filterButtons[i].addEventListener('click', function () {
            currentFilter = this.getAttribute('data-filter');
            for (var j = 0; j < filterButtons.length; j++) {
                filterButtons[j].classList.toggle('is-active', filterButtons[j] === this);
            }
            renderTasks();
        });
    }

    document.getElementById('refresh-tasks').addEventListener('click', loadTasks);
    loadTasks();
}

async function requestJson(url, options) {
    var response = await fetch(url, options);
    if (!response.ok) {
        throw new Error('HTTP ' + response.status);
    }
    return response.json();
}

function normalizeStatus(status) {
    return (status || 'TODO').toUpperCase();
}

function statusLabel(status) {
    var labels = {
        TODO: '待处理',
        DOING: '进行中',
        DONE: '已完成'
    };
    var normalized = normalizeStatus(status);
    return labels[normalized] || normalized;
}

function formatDate(value) {
    if (!value) {
        return '时间未知';
    }
    var date = new Date(value);
    if (Number.isNaN(date.getTime())) {
        return '时间未知';
    }
    return date.toLocaleString('zh-CN', {
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit'
    });
}

function initAiAssistant(role) {
    var fab = document.getElementById('ai-fab');
    var drawer = document.getElementById('ai-drawer');
    var backdrop = document.getElementById('ai-backdrop');
    var closeButton = document.getElementById('drawer-close');
    var messages = document.getElementById('chat-messages');
    var input = document.getElementById('message-input');
    var sendBtn = document.getElementById('send-btn');
    var sending = false;

    function setDrawerOpen(open) {
        drawer.classList.toggle('is-open', open);
        fab.classList.toggle('is-open', open);
        backdrop.classList.toggle('is-visible', open);
        drawer.setAttribute('aria-hidden', open ? 'false' : 'true');
        fab.setAttribute('aria-expanded', open ? 'true' : 'false');
        fab.setAttribute('aria-label', open ? '关闭智能助手' : '打开智能助手');
        if (open) {
            window.setTimeout(function () {
                input.focus();
            }, 220);
        }
    }

    function scrollToBottom() {
        messages.scrollTop = messages.scrollHeight;
    }

    function addBubble(text, who) {
        var row = document.createElement('div');
        row.className = 'msg ' + (who === 'user' ? 'msg-user' : 'msg-ai');
        var bubble = document.createElement('div');
        bubble.className = 'bubble';
        bubble.textContent = text;
        row.appendChild(bubble);
        messages.appendChild(row);
        scrollToBottom();
        return bubble;
    }

    function setSending(value) {
        sending = value;
        sendBtn.disabled = value;
        input.disabled = value;
    }

    async function send() {
        var message = input.value.trim();
        if (!message || sending) {
            return;
        }

        addBubble(message, 'user');
        input.value = '';
        setSending(true);

        var aiBubble = addBubble('正在思考...', 'ai');
        aiBubble.classList.add('bubble-thinking');
        var hasReceivedText = false;

        function appendText(text) {
            if (!text) {
                return;
            }
            if (!hasReceivedText) {
                hasReceivedText = true;
                aiBubble.classList.remove('bubble-thinking');
                aiBubble.textContent = '';
            }
            aiBubble.textContent += text;
            scrollToBottom();
        }

        var url = '/api/ai/agent/stream?message=' + encodeURIComponent(message) +
                  '&role=' + encodeURIComponent(role);

        try {
            var response = await fetch(url, {
                method: 'GET',
                headers: {
                    'Accept': 'text/event-stream'
                },
                cache: 'no-store'
            });

            if (!response.ok) {
                throw new Error('HTTP ' + response.status);
            }
            if (!response.body) {
                throw new Error('当前浏览器不支持流式响应');
            }

            var reader = response.body.getReader();
            var decoder = new TextDecoder('utf-8');
            var buffer = '';

            function handleEvent(eventText) {
                var lines = eventText.split(/\r?\n/);
                var dataLines = [];
                for (var i = 0; i < lines.length; i++) {
                    if (lines[i].indexOf('data:') === 0) {
                        dataLines.push(lines[i].slice(5).replace(/^ /, ''));
                    }
                }
                if (dataLines.length > 0) {
                    appendText(dataLines.join('\n'));
                }
            }

            function consumeEvents(flush) {
                while (true) {
                    var boundary = buffer.match(/\r?\n\r?\n/);
                    if (!boundary) {
                        break;
                    }
                    var eventText = buffer.slice(0, boundary.index);
                    buffer = buffer.slice(boundary.index + boundary[0].length);
                    handleEvent(eventText);
                }
                if (flush && buffer.trim()) {
                    handleEvent(buffer);
                    buffer = '';
                }
            }

            try {
                while (true) {
                    var result = await reader.read();
                    if (result.done) {
                        break;
                    }
                    buffer += decoder.decode(result.value, { stream: true });
                    consumeEvents(false);
                }

                buffer += decoder.decode();
                consumeEvents(true);
            } finally {
                reader.releaseLock();
            }

            if (!hasReceivedText) {
                aiBubble.classList.remove('bubble-thinking');
                aiBubble.textContent = '暂时没有收到回复，请稍后再试。';
            }
        } catch (error) {
            if (hasReceivedText) {
                aiBubble.textContent += '\n\n（连接中断，请稍后再试。）';
            } else {
                aiBubble.classList.remove('bubble-thinking');
                aiBubble.textContent = '网络出错了，请稍后再试。';
            }
            scrollToBottom();
        } finally {
            setSending(false);
            input.focus();
        }
    }

    fab.addEventListener('click', function () {
        setDrawerOpen(!drawer.classList.contains('is-open'));
    });
    closeButton.addEventListener('click', function () {
        setDrawerOpen(false);
    });
    backdrop.addEventListener('click', function () {
        setDrawerOpen(false);
    });
    document.addEventListener('keydown', function (event) {
        if (event.key === 'Escape') {
            setDrawerOpen(false);
            closeSidebar();
        }
    });

    sendBtn.addEventListener('click', send);
    input.addEventListener('keydown', function (event) {
        if (event.key === 'Enter' && !event.isComposing) {
            send();
        }
    });
}
