(() => {
  const $ = (id) => document.getElementById(id);
  const tabs = [...document.querySelectorAll('[data-settings-tab]')];
  const panels = [...document.querySelectorAll('[data-settings-panel]')];
  const protectedTabs = ['profile', 'security', 'history'];
  let profile = null;

  function showMessage(id, message, success = true) {
    const element = $(id);
    element.textContent = message;
    element.className = `small ms-3 ${success ? 'text-success' : 'text-danger'}`;
  }

  function activatePanel(name) {
    tabs.forEach((tab) => {
      const active = tab.dataset.settingsTab === name;
      tab.classList.toggle('active', active);
      tab.setAttribute('aria-selected', String(active));
    });
    panels.forEach((panel) => { panel.hidden = panel.dataset.settingsPanel !== name; });
  }

  function setGuest(message) {
    profile = null;
    $('settingsUserBadge').textContent = 'Guest';
    $('authNotice').classList.remove('d-none');
    $('authNotice').querySelector('[data-auth-message]').textContent = message;
    $('profileForm').classList.add('d-none');
    $('passwordForm').classList.add('d-none');
    document.querySelectorAll('[data-settings-tab]').forEach((tab) => {
      tab.hidden = protectedTabs.includes(tab.dataset.settingsTab);
    });
    $('customerPortalLink').hidden = true;
    $('adminPortalLink').hidden = true;
    $('customerFooterLink').hidden = true;
    $('adminFooterLink').hidden = true;
    activatePanel('appearance');
  }

  function fillProfile(user) {
    $('profileUsername').value = user.username || '';
    $('profileEmail').value = user.email || '';
    $('profileDisplayName').value = user.displayName || '';
    $('profilePhone').value = user.phone || '';
  }

  tabs.forEach((tab) => tab.addEventListener('click', () => {
    if (tab.hidden) return;
    activatePanel(tab.dataset.settingsTab);
    if (tab.dataset.settingsTab === 'history') loadHistory();
  }));

  document.querySelectorAll('[data-password-toggle]').forEach((button) => {
    button.addEventListener('click', () => {
      const input = $(button.dataset.passwordToggle);
      const reveal = input.type === 'password';
      input.type = reveal ? 'text' : 'password';
      button.textContent = reveal ? 'Hide' : 'Show';
      button.setAttribute('aria-pressed', String(reveal));
      button.setAttribute('aria-label', `${reveal ? 'Hide' : 'Show'} ${input.labels?.[0]?.textContent?.trim() || 'password'}`);
    });
  });

  $('profileForm').addEventListener('submit', async (event) => {
    event.preventDefault();
    const submit = $('profileForm').querySelector('[type="submit"]');
    submit.disabled = true;
    try {
      profile = await NS.request('/api/auth/profile', {
        method: 'PUT',
        body: { displayName: $('profileDisplayName').value.trim(), phone: $('profilePhone').value.trim() }
      });
      fillProfile(profile);
      $('settingsUserBadge').textContent = `${profile.displayName || profile.username} · ${profile.role === 'CUSTOMER' ? 'Customer' : 'Admin'}`;
      showMessage('profileMessage', 'Profile saved.');
    } catch (error) {
      showMessage('profileMessage', error.message, false);
    } finally {
      submit.disabled = false;
    }
  });

  $('passwordForm').addEventListener('submit', async (event) => {
    event.preventDefault();
    const currentPassword = $('currentPassword').value;
    const newPassword = $('newPassword').value;
    if (newPassword !== $('confirmNewPassword').value) {
      showMessage('passwordMessage', 'The new passwords do not match.', false);
      return;
    }
    const submit = $('passwordForm').querySelector('[type="submit"]');
    submit.disabled = true;
    try {
      await NS.request('/api/auth/password', { method: 'POST', body: { currentPassword, newPassword } });
      $('passwordForm').reset();
      document.querySelectorAll('[data-password-toggle]').forEach((button) => {
        $(button.dataset.passwordToggle).type = 'password';
        button.textContent = 'Show';
        button.setAttribute('aria-pressed', 'false');
      });
      showMessage('passwordMessage', 'Password updated.');
    } catch (error) {
      showMessage('passwordMessage', error.message, false);
    } finally {
      submit.disabled = false;
    }
  });

  async function loadHistory() {
    if (!profile) return;
    const body = $('historyBody');
    body.innerHTML = '<tr><td class="text-muted">Loading history…</td></tr>';
    try {
      if (profile.role === 'CUSTOMER') {
        $('historyDescription').textContent = 'Your reservations and their current status.';
        const bookings = await NS.request('/api/customer/bookings');
        renderRows(['PNR', 'Train', 'Journey date', 'Class', 'Fare estimate', 'Status'], bookings.map((booking) => [
          booking.pnr, `${booking.trainName} (#${booking.trainNo})`, booking.journeyDate,
          booking.classCode, `₹${(booking.fareMinor / 100).toFixed(2)}`, booking.status
        ]));
      } else {
        $('historyDescription').textContent = 'Recent administrative changes made in this installation.';
        const activity = await NS.request('/api/admin/activity');
        renderRows(['When', 'Administrator', 'Action', 'Item', 'Details'], activity.map((entry) => [
          entry.createdAt ? new Date(entry.createdAt).toLocaleString() : '', entry.actor,
          entry.action, `${entry.entityType}: ${entry.entityId}`, entry.details
        ]));
      }
    } catch (error) {
      renderRows(['History'], [[error.message]]);
    }
  }

  function renderRows(headers, rows) {
    const head = $('historyHead');
    const header = document.createElement('tr');
    headers.forEach((label) => {
      const cell = document.createElement('th');
      cell.scope = 'col';
      cell.textContent = label;
      header.append(cell);
    });
    head.replaceChildren(header);
    const body = $('historyBody');
    body.replaceChildren();
    if (!rows.length) rows = [['No history records found.']];
    rows.forEach((values) => {
      const row = document.createElement('tr');
      values.forEach((value) => {
        const cell = document.createElement('td');
        cell.textContent = value == null ? '' : String(value);
        row.append(cell);
      });
      body.append(row);
    });
  }

  async function initialize() {
    try {
      profile = await NS.user();
      if (!profile) {
        setGuest('Sign in to edit your profile, change your password, or view account history.');
        return;
      }
      $('authNotice').classList.add('d-none');
      $('settingsUserBadge').textContent = `${profile.displayName || profile.username} · ${profile.role === 'CUSTOMER' ? 'Customer' : 'Admin'}`;
      $('customerPortalLink').hidden = profile.role !== 'CUSTOMER';
      $('customerFooterLink').hidden = profile.role !== 'CUSTOMER';
      $('adminPortalLink').hidden = profile.role === 'CUSTOMER';
      $('adminFooterLink').hidden = profile.role === 'CUSTOMER';
      document.querySelectorAll('[data-settings-tab]').forEach((tab) => { tab.hidden = false; });
      $('profileForm').classList.remove('d-none');
      $('passwordForm').classList.remove('d-none');
      fillProfile(profile);
      activatePanel('appearance');
    } catch (error) {
      setGuest('We could not load your account. Refresh the page or sign in again.');
    }
  }

  initialize();
})();
