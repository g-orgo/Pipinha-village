// Priority: -100
if (global.runtime.datagenDialog) {
  runNpcDatagen("witch", {
    name: "Evelyne",
    intro: [
      "Hello. I am Evelyne. I practiced that part.",
      "I know who YOU are! ...That sounded like a threat. It was going to be a compliment.",
      "Caroline told me all about your little trip to the Nether. I'll be needing to see your findings for my research! Please. People say please.",
      "Oh I'm also supposed to sell you some magical stuff I've been working on. Caroline said so, and I can never tell if she's joking. I don't think she jokes."
    ],
    chatter: {
      friendship0: [
        "Begone! ...No, wait, that one is for spirits. Hello!",
        ["I made everything more expensive, please don't buy it.", "That's a lie actually, Caroline audits my books regularly..."],
        "What do you want!? ...There's a nicer way to ask that. I had it written down.",
        ["I didn't do it I swear, I bet Leon did it!", "Oh? Caroline didn't send you? Nevermind then."],
        "Sorry, I don't do tarot readings. Not that kind of witch.",
        ["* It appears that Evelyne is sleepwalking *", "* Would be best to leave your payment somewhere nearby... *"],
        "...Hmmmmm? Oh, you're a person. Good day @i. If it's day."
      ],
      friendship1: [
        "What have you found today? You aren't holding out on me right?",
        ["I don't understand that Haruna... She says nothing, and everyone likes her.", "I say everything, and people remember they left something in the oven!"],
        ["Do you have an appointment?", "Sorry, I've been asking everyone that, I can't find my calendar..."],
        ["Maria came about those Miracle Potions again! She also asked how I was doing.", "I answered for forty minutes. I think it was a shorter question."],
        ["Found any weird bugs lately? I know a person that really likes weird bugs.", "I really need a favor from them, but I don't want anyone asking questions."]
      ],
      friendship2: [
        "There are forces at work you cannot imagine @i. Small talk, for example. Who controls it?",
        "I fell asleep standing up in Caroline's meeting. It went quiet, so I woke up and clapped. It was not over.",
        "* You hear snoring as you approach. Evelyne is once again fast sleep while standing. *",
        ["I'm a fountain of blood. In the shape of a girl...", "I guess that makes you a bird? So they say of course."],
        ["I've been studying the magic around here for a few seasons, there's definitely more to be found...", "...Keep that between us."],
        "There is a deeper magic in this valley, I can sense it and you can too.",
      ],
      friendship3: [
        "I've been practicing small talk! Look: there is weather today. ...That's as far as I got.",
        ["* You cannot tell if Evelyne is half asleep or about to yell strange things at you *", "Hmmm? Are we having a conversation? How long have I been in it?"],
        ["My plans are measured in centuries...", "...But I cannot for the life of me remember where I put them..."],
        "I thought I could organize my worktable.... How Scandinavian of me!",
        ["Ace has been such a treasure for finding me herbs.", "I actually realllly hate being out in nature so I can appreciate a person that does."],
        ["Just because the mind can make up whatever it wants, doesn't mean that it'll never come true...", "So sayeth the matron saint!"],
        "I made a breakthrough last night! I ran out to tell someone, but it was four in the morning. So the cauldron knows, and now you!",
        "Please buy something, I need to bribe Aiden for mining equipment! He told me to 'just ask'. That is clearly a trap."
      ],
      friendship4: [
        ["That stupid moon lady keeps yelling at me in my sleep!", "What's so wrong with hoarding? I might need this stuff again at some point!"],
        "Did you know people visit each other for no reason at all? Ace told me. I've been thinking about it for three days...",
        "You shouldn't let poets lie to you!! And by poets I mean that Leon!!!",
        ["I've seen it in a vision!", "The crust of the Nether sinking to the bottom of the abyss, descending into the heavens!", "Purified into crystline fields of agonizing brightness!", "I'm certain it shall come to pass!"],
        ["Welcome back @i! I have your special order somewhere around here, let me fetch it...", "Oh you didn't order anything? What am I supposed to do with 48 pounds of plorts?"],
        ["Carlos keeps trying to give me these raw deals! Who has the time to make that much Truffle Tea?", "Why would anyone want that much?"]
      ],
      friendship5: [
        "Moon lady and I are on better terms these days but I still think she's way more aggressive than she should be...",
        "We're friends, right? I looked it up. Friends help each other clean the house. The book had a drawing and everything!",
        ["Did you know that in some worlds, people train bugs and dragons to fight against each other?", "They let children do this, for money even!"],
        ["Can you tell Vernoica there's another typo in the 12 edition of 'Gneiss' Dictionary of Geology & Mineralogy'?", "Honestly literature these days is in shambles, its embarrassing."],
        ["Aiden keeps bringing me coffee every morning and I haven't figured out why...", "Maybe we have another occult researcher on our hands!"],
      ],
    },
    giftResponse: {
      loved: [
        "Where did you find this @i!? I've been looking for one of these for ages!",
        ["I NEED ANOTHER.", "...No. Thank you comes first. Thank you. THEN I need another."],
        "This will keep me going for another few days, thank you @i.",
        "Such a peculiar specimen... I think I'll keep it for my permanent collection.",
        "You got it right! Nobody gets it right! Is this when people hug? I'll just stand here very happy. Thank you @i!"
      ],
      liked: [
        "I've been meaning to get more of these, thank you.",
        ["Who sent you? Do they know?", "You seem confused, nevermind then.", "Oh give me that before you go, I kinda want it."],
        "For me? To keep? I have a shelf for things people gave me. There's room. There's a lot of room.",
        ["Sorry I don't have any money right now.", "Oh, you're just giving it to me? Just like that? Okay weirdo."],
        "I can see why you would think this would be interesting to me."
      ],
      neutral: [
        "Oh I needed more of these.",
        "You can put it in the pile over there. It's my good pile. That was praise.",
        "Uhhhh I don't really research these types of things but I'm sure I could find a use for it!",
        ["This is kinda boring, is this supposed to be for my research or a gift?", "Don't answer that, it's better that way."],
        ["Hmmmmmm......", "...", "...", "* You can't tell if Evelyne is studying the gift or has silently fallen asleep... *"]
      ],
      disliked: [
        "Woah, I didn't even know something this gross existed.",
        "Oh I don't really need more cleaning supplies.",
        ["I guess I could put this in my perpetual soup that kills people...", "...That was a joke. Nobody ever laughs at that one. I'll take it off the list."],
        "Is that for me? Why?",
        "I think this is more Maria's speed if you know what I mean."
      ],
      hated: [
        "Hmmmmm...? Is this one of those jokes everyone gets but me?",
        "I don't have space to keep this.",
        "Is this what you give to someone you don't like? I'm really asking. I can't tell.",
        ["* You hear aggressively loud fake snoring. *", "* It appears Evelyne does not want this. *"],
        "I read a whole book about gifts. This wasn't in it.",
        ["Oh, why are you giving this to me? I don't want this.", "Nobody wants this."]
      ],
    },
    unique: [
      {
        name: "five_gift",
        text: [
          "I got you a present. Friends do that. I checked in three different books.",
          "Take this peculiar device and put it near your animals!",
          "It's imbued with the power of the sun and makes your animals feel as though they've been pet!",
          "Normally it's nearly impossible to get one of these things, but I know what it's like to wait all day for someone to say hi.",
          "Don't tell Maria! She says nothing replaces a real hand, and I never know what to answer when someone is smiling."
        ]
      },
    ]
  });
}
