/** @type {import('tailwindcss').Config} */
module.exports = {
  content: ["./index.html", "./src/**/*.{vue,ts,tsx}"],
  darkMode: "class",
  theme: {
    extend: {
      colors: {
        // 整体主背景：浅色偏薄荷绿
        sidebar: "hsl(160 40% 96%)",
        chat: "hsl(160 40% 98%)",
        panel: "hsl(160 35% 97%)",
        border: "hsl(210 16% 87%)"
      },
      // 深色模式颜色覆盖
      darkMode: {
        sidebar: "hsl(220 20% 12%)",
        chat: "hsl(220 20% 10%)",
        panel: "hsl(220 20% 14%)",
        border: "hsl(210 16% 25%)"
      },
      boxShadow: {
        soft: "0 10px 40px rgba(0,0,0,0.35)"
      }
    }
  },
  plugins: [
    function customScrollbar({ addUtilities }) {
      const newUtilities = {
        ".thin-scrollbar": {
          "scrollbar-width": "thin",
          "scrollbar-color": "rgba(148, 163, 184, 0.6) transparent"
        },
        ".thin-scrollbar::-webkit-scrollbar": {
          width: "6px",
          height: "6px"
        },
        ".thin-scrollbar::-webkit-scrollbar-track": {
          background: "transparent"
        },
        ".thin-scrollbar::-webkit-scrollbar-thumb": {
          backgroundColor: "rgba(148, 163, 184, 0.6)",
          borderRadius: "999px"
        }
      };
      addUtilities(newUtilities, ["responsive"]);
    }
  ]
};


