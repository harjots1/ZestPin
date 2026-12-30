const TABS = [
  { screen: 'home', label: 'Home', icon: 'M4 11l8-7 8 7v9h-5v-6H9v6H4z' },
  { screen: 'history', label: 'History', icon: 'M12 4a8 8 0 1 1 0 16 8 8 0 0 1 0-16zM12 8v4.500l3 2' },
  { screen: 'people', label: 'People', icon: 'M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM5 20c0-3.500 3-5 7-5s7 1.500 7 5' },
];

// The owner's menu. On phones it sits at the bottom, where a thumb can reach it.
export default function Tabs({ screen, onOpen }) {
  return (
    <nav className="tabs" aria-label="Main">
      {TABS.map((tab) => (
        <button
          key={tab.screen}
          type="button"
          aria-current={screen === tab.screen ? 'page' : undefined}
          onClick={() => onOpen(tab.screen)}
        >
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d={tab.icon} />
          </svg>
          {tab.label}
        </button>
      ))}
    </nav>
  );
}
