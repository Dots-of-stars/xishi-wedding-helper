document.addEventListener('DOMContentLoaded', function () {
    var role = localStorage.getItem('role') || 'GUEST';

    var roleNames = {
        GROOM: '新郎',
        BRIDE: '新娘',
        FATHER: '爸爸',
        MOTHER: '妈妈',
        SIBLING: '兄弟姐妹',
        HOST: '总管',
        GUEST: '宾客'
    };

    var roleLabel = document.getElementById('role-label');
    if (roleLabel) {
        roleLabel.textContent = roleNames[role] || '宾客';
    }

    var messages = document.getElementById('chat-messages');
    var input = document.getElementById('message-input');
    var sendBtn = document.getElementById('send-btn');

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
    }

    function send() {
        var message = input.value.trim();
        if (!message) {
            return;
        }

        addBubble(message, 'user');
        input.value = '';

        var thinkingRow = document.createElement('div');
        thinkingRow.className = 'msg msg-ai';
        var thinkingBubble = document.createElement('div');
        thinkingBubble.className = 'bubble bubble-thinking';
        thinkingBubble.textContent = '正在思考...';
        thinkingRow.appendChild(thinkingBubble);
        messages.appendChild(thinkingRow);
        scrollToBottom();

        var url = '/api/ai/agent?message=' + encodeURIComponent(message) +
                  '&role=' + encodeURIComponent(role);

        fetch(url)
            .then(function (res) {
                if (!res.ok) {
                    throw new Error('HTTP ' + res.status);
                }
                return res.text();
            })
            .then(function (text) {
                messages.removeChild(thinkingRow);
                addBubble(text, 'ai');
            })
            .catch(function () {
                messages.removeChild(thinkingRow);
                addBubble('网络出错了，请稍后再试。', 'ai');
            });
    }

    sendBtn.addEventListener('click', send);
    input.addEventListener('keydown', function (e) {
        if (e.key === 'Enter') {
            send();
        }
    });
});
