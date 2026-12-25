import { defineConfig } from 'vitepress'

export default defineConfig({
  lang: 'zh-CN',
  title: 'Jiwei 积微',
  description: '以英语词集 JSON 驱动的 Android 学习应用',
  head: [
    ['link', { rel: 'icon', href: '/logo.svg', type: 'image/svg+xml' }],
    ['meta', { name: 'theme-color', content: '#5e7d17' }]
  ],
  themeConfig: {
    logo: '/logo.svg',
    nav: [
      { text: '首页', link: '/' },
      { text: '使用说明', link: '/guide' },
      { text: 'JSON 格式', link: '/json' },
      { text: '示意图', link: '/diagram' },
      { text: 'GitHub', link: 'https://github.com/guloi/Jiwei' }
    ],
    sidebar: [
      {
        text: '文档',
        items: [
          { text: '使用说明', link: '/guide' },
          { text: 'JSON 格式', link: '/json' },
          { text: '示意图格式', link: '/diagram' }
        ]
      }
    ],
    socialLinks: [
      { icon: 'github', link: 'https://github.com/guloi/Jiwei' }
    ],
    sidebarMenuLabel: '菜单',
    outlineTitle: '本页目录',
    returnToTopLabel: '回到顶部',
    darkModeSwitchLabel: '外观',
    lightModeSwitchTitle: '切换到浅色模式',
    darkModeSwitchTitle: '切换到深色模式',
    langMenuLabel: '切换语言',
    docFooter: {
      prev: '上一页',
      next: '下一页'
    },
    notFound: {
      code: '404',
      title: '页面不存在',
      quote: '这个地址没有对应的页面，可能链接过期了。',
      linkLabel: '返回首页',
      linkText: '返回首页'
    },
    footer: {
      message: 'Jiwei · 积微成著，学而时习',
      copyright: 'Android · Jetpack Compose · Material 3'
    }
  }
})
