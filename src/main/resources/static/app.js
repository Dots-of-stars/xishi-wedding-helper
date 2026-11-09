document.addEventListener('DOMContentLoaded', function () {
    var buttons = document.querySelectorAll('.role-btn');
    for (var i = 0; i < buttons.length; i++) {
        buttons[i].addEventListener('click', function () {
            var role = this.getAttribute('data-role');
            localStorage.setItem('role', role);
            window.location.href = '/chat';
        });
    }
});
